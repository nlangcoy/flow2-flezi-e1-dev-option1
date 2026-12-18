package com.fpt.fleziflow2.userregistration.exception;

public class UserExistsException extends RuntimeException {

	private static final long serialVersionUID = 1L;

	public UserExistsException(String message) {
		super(message);
	}
}
