package com.fpt.fleziflow2.userregistration.dto;

import jakarta.validation.constraints.Email;

public class UserCredentialsDTO {

	@Email(message = "Email must be a valid RFC 5322 email address.")
	private String email;

	private String password;

	public UserCredentialsDTO() {
	}

	public UserCredentialsDTO(String email, String password) {
		this.email = email;
		this.password = password;
	}

	public String getEmail() {
		return email;
	}

	public void setEmail(String email) {
		this.email = email;
	}

	public String getPassword() {
		return password;
	}

	public void setPassword(String password) {
		this.password = password;
	}
}
