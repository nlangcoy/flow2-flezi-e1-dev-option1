package com.fpt.fleziflow2.userregistration.service;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Date;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.fpt.fleziflow2.userregistration.dto.UserDTO;
import com.fpt.fleziflow2.userregistration.dto.UserCredentialsDTO;
import com.fpt.fleziflow2.userregistration.exception.UserExistsException;
import com.fpt.fleziflow2.userregistration.exception.UserValidationException;
import com.fpt.fleziflow2.userregistration.model.User;
import com.fpt.fleziflow2.userregistration.repository.UserRepository;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;

@Service
public class UserService {

	private static final int MAX_FAILED_LOGIN_ATTEMPTS = 5;
	private static final int LOCKOUT_MINUTES = 15;

	private final UserRepository userRepository;
	private final PasswordEncoder passwordEncoder;
	private final Validator validator;

	public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder, Validator validator) {
		this.userRepository = userRepository;
		this.passwordEncoder = passwordEncoder;
		this.validator = validator;
	}

	public UserDTO addUser(UserCredentialsDTO registrationDTO) {
		UserCredentialsDTO credentials = validateCredentials(registrationDTO);
		String email = credentials.getEmail();

		if (userRepository.existsByEmail(email)) {
			throw new UserExistsException("A user with email " + email + " already exists.");
		}

		User user = new User(email, passwordEncoder.encode(credentials.getPassword()));
		User savedUser = userRepository.save(user);
		Date createdAt = Date.from(savedUser.getCreatedAt().atZone(ZoneId.systemDefault()).toInstant());

		return new UserDTO(savedUser.getId(), savedUser.getEmail(), createdAt);
	}

	@Transactional
	public Optional<String> authenticate(UserCredentialsDTO loginDTO) {
		UserCredentialsDTO credentials = validateCredentials(loginDTO);
		Optional<User> userResult = userRepository.findByEmailForUpdate(credentials.getEmail());
		if (userResult.isEmpty()) {
			return Optional.empty();
		}

		User user = userResult.get();
		LocalDateTime now = LocalDateTime.now();
		if (user.isLockedAt(now)) {
			return Optional.empty();
		}

		if (!passwordEncoder.matches(credentials.getPassword(), user.getPasswordHash())) {
			if (user.getLockedUntil() != null) {
				user.clearFailedLoginAttempts();
			}
			user.recordFailedLogin(now, MAX_FAILED_LOGIN_ATTEMPTS, LOCKOUT_MINUTES);
			return Optional.empty();
		}

		user.clearFailedLoginAttempts();
		return Optional.of(user.getEmail());
	}

	private UserCredentialsDTO validateCredentials(UserCredentialsDTO credentials) {
		if (credentials == null) {
			throw new UserValidationException("Email and password are required.");
		}

		String email = trim(credentials.getEmail());
		String password = trim(credentials.getPassword());

		if (email.isEmpty()) {
			throw new UserValidationException("Email is required.");
		}
		email = email.toLowerCase(Locale.ROOT);
		if (email.length() > User.EMAIL_MAX_LENGTH) {
			throw new UserValidationException("Email must be no longer than "
					+ User.EMAIL_MAX_LENGTH + " characters.");
		}

		Set<ConstraintViolation<UserCredentialsDTO>> violations =
				validator.validateValue(UserCredentialsDTO.class, "email", email);
		if (!violations.isEmpty()) {
			throw new UserValidationException(violations.iterator().next().getMessage());
		}

		if (password.length() < 8) {
			throw new UserValidationException("Password must be at least 8 characters long.");
		}
		if (!password.matches("[A-Za-z0-9]+")) {
			throw new UserValidationException("Password must contain only letters and numbers.");
		}

		return new UserCredentialsDTO(email, password);
	}

	private String trim(String value) {
		return value == null ? "" : value.trim();
	}
}
