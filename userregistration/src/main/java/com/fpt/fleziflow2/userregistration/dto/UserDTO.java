package com.fpt.fleziflow2.userregistration.dto;

import java.util.Date;

public class UserDTO {

	private int id;
	private String email;
	private Date createdAt;

	public UserDTO() {
	}

	public UserDTO(int id, String email, Date createdAt) {
		this.id = id;
		this.email = email;
		this.createdAt = createdAt;
	}

	public int getId() {
		return id;
	}

	public void setId(int id) {
		this.id = id;
	}

	public String getEmail() {
		return email;
	}

	public void setEmail(String email) {
		this.email = email;
	}

	public Date getCreatedAt() {
		return createdAt;
	}

	public void setCreatedAt(Date createdAt) {
		this.createdAt = createdAt;
	}
}
