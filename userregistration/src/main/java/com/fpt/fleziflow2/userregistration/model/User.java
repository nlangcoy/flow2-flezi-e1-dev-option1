package com.fpt.fleziflow2.userregistration.model;

import java.time.LocalDateTime;
import java.util.Locale;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

@Entity
@Table(
		name = "user_registrations",
		indexes = @Index(name = "uk_user_registrations_email", columnList = "email", unique = true))
public class User {

	public static final int EMAIL_MAX_LENGTH = 254;
	public static final int PASSWORD_HASH_MAX_LENGTH = 255;

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Integer id;

	@Column(nullable = false, length = EMAIL_MAX_LENGTH)
	private String email;

	@Column(nullable = false, length = PASSWORD_HASH_MAX_LENGTH)
	private String passwordHash;

	@Column(nullable = false)
	private LocalDateTime createdAt;

	@Column(nullable = false)
	private int failedLoginAttempts;

	private LocalDateTime lockedUntil;

	protected User() {
	}

	public User(String email, String passwordHash) {
		this.email = email;
		this.passwordHash = passwordHash;
	}

	@PrePersist
	@PreUpdate
	void prepareForInsert() {
		if (email != null) {
			email = email.toLowerCase(Locale.ROOT);
		}
		if (createdAt == null) {
			createdAt = LocalDateTime.now();
		}
	}

	public Integer getId() {
		return id;
	}

	public String getEmail() {
		return email;
	}

	public void setEmail(String email) {
		this.email = email;
	}

	public String getPasswordHash() {
		return passwordHash;
	}

	public void setPasswordHash(String passwordHash) {
		this.passwordHash = passwordHash;
	}

	public LocalDateTime getCreatedAt() {
		return createdAt;
	}

	public int getFailedLoginAttempts() {
		return failedLoginAttempts;
	}

	public LocalDateTime getLockedUntil() {
		return lockedUntil;
	}

	public boolean isLockedAt(LocalDateTime time) {
		return lockedUntil != null && lockedUntil.isAfter(time);
	}

	public void recordFailedLogin(LocalDateTime now, int maxAttempts, int lockoutMinutes) {
		failedLoginAttempts++;
		if (failedLoginAttempts >= maxAttempts) {
			lockedUntil = now.plusMinutes(lockoutMinutes);
		}
	}

	public void clearFailedLoginAttempts() {
		failedLoginAttempts = 0;
		lockedUntil = null;
	}
}
