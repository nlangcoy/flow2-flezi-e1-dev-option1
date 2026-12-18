package com.fpt.fleziflow2.userregistration;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.fpt.fleziflow2.userregistration.model.User;
import com.fpt.fleziflow2.userregistration.repository.UserRepository;

@SpringBootApplication
public class UserregistrationApplication {

	private static final String ADMIN_EMAIL = "admin@fpt.com";
	private static final String ADMIN_PASSWORD = "FPTcebu123";

	public static void main(String[] args) {
		SpringApplication.run(UserregistrationApplication.class, args);
	}

	@Bean
	CommandLineRunner seedAdminUser(UserRepository userRepository, PasswordEncoder passwordEncoder) {
		return args -> {
			if (!userRepository.existsByEmail(ADMIN_EMAIL)) {
				userRepository.save(new User(ADMIN_EMAIL, passwordEncoder.encode(ADMIN_PASSWORD)));
			}
		};
	}

}
