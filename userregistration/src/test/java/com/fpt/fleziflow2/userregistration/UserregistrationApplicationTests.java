package com.fpt.fleziflow2.userregistration;

import java.util.UUID;
import java.time.LocalDateTime;
import java.time.Instant;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

import com.fpt.fleziflow2.userregistration.model.User;
import com.fpt.fleziflow2.userregistration.repository.UserRepository;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@AutoConfigureMockMvc
class UserregistrationApplicationTests {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private UserRepository userRepository;

	@Autowired
	private PasswordEncoder passwordEncoder;

	@Test
	void contextLoads() {
	}

	@Test
	void registrationIsAvailableWithoutAuthentication() throws Exception {
		String email = UUID.randomUUID() + "@fpt.com";
		String requestBody = """
				{
				  "email": "%s",
				  "password": "FPTcebu123"
				}
				""".formatted(email);

		mockMvc.perform(post("/register")
						.contentType(MediaType.APPLICATION_JSON)
						.content(requestBody))
				.andExpect(status().isCreated())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
				.andExpect(content().string(org.hamcrest.Matchers.containsString(email)));
	}

	@Test
	void registrationStoresPasswordAsHash() throws Exception {
		String email = UUID.randomUUID() + "@fpt.com";
		String password = "FPTcebu123";

		register(email, password);

		User user = userRepository.findByEmail(email).orElseThrow();
		assertNotEquals(password, user.getPasswordHash());
		assertTrue(passwordEncoder.matches(password, user.getPasswordHash()));
	}

	@Test
	void registeringExistingEmailReturnsConflictWithoutDuplicate() throws Exception {
		String email = UUID.randomUUID() + "@fpt.com";
		register(email, "FPTcebu123");

		mockMvc.perform(post("/register")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"email":"%s","password":"Another123"}
								""".formatted(email)))
				.andExpect(status().isConflict())
				.andExpect(content().string(org.hamcrest.Matchers.containsString("already exists")));

		assertTrue(userRepository.existsByEmail(email));
		assertEquals(1, userRepository.findAll().stream()
				.filter(user -> email.equals(user.getEmail()))
				.count());
	}

	@Test
	void registrationWithInvalidEmailReturnsBadRequestFieldMessage() throws Exception {
		mockMvc.perform(post("/register")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"email":"not-an-email","password":"FPTcebu123"}
								"""))
				.andExpect(status().isBadRequest())
				.andExpect(content().string("Email must be a valid RFC 5322 email address."));
	}

	@Test
	void registrationWithShortPasswordReturnsBadRequestFieldMessage() throws Exception {
		mockMvc.perform(post("/register")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"email":"%s@fpt.com","password":"short1"}
								""".formatted(UUID.randomUUID())))
				.andExpect(status().isBadRequest())
				.andExpect(content().string("Password must be at least 8 characters long."));
	}

	@Test
	void loginReturnsJwtForValidCredentials() throws Exception {
		String email = UUID.randomUUID() + "@fpt.com";
		String credentials = """
				{
				  "email": "%s",
				  "password": "FPTcebu123"
				}
				""".formatted(email);

		mockMvc.perform(post("/register")
						.contentType(MediaType.APPLICATION_JSON)
						.content(credentials))
				.andExpect(status().isCreated());

		var loginResult = mockMvc.perform(post("/login")
						.contentType(MediaType.APPLICATION_JSON)
						.content(credentials))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.token").isNotEmpty())
				.andExpect(jsonPath("$.expiresAt").isNotEmpty())
				.andReturn();
		assertTrue(loginResult.getResponse().getHeader("Set-Cookie").contains("HttpOnly"));
		assertNotNull(loginResult.getResponse().getCookie("AUTH_TOKEN"));
		Matcher expiryMatcher = Pattern.compile("\"expiresAt\":\"([^\"]+)\"")
				.matcher(loginResult.getResponse().getContentAsString());
		assertTrue(expiryMatcher.find(), "Login response should include token expiry.");
		assertTrue(Instant.parse(expiryMatcher.group(1)).isAfter(Instant.now()));
	}

	@Test
	void loginWithWrongPasswordReturnsGenericUnauthorizedMessage() throws Exception {
		String email = UUID.randomUUID() + "@fpt.com";
		register(email, "FPTcebu123");

		login(email, "WrongPass123")
				.andExpect(status().isUnauthorized())
				.andExpect(content().string("Invalid email or password"));
	}

	@Test
	void passwordHashVerificationRoundTrips() throws Exception {
		String email = UUID.randomUUID() + "@fpt.com";
		String password = "FPTcebu123";
		register(email, password);

		String storedHash = userRepository.findByEmail(email).orElseThrow().getPasswordHash();
		assertTrue(passwordEncoder.matches(password, storedHash));
	}

	@Test
	void seededAdminCanLogIn() throws Exception {
		mockMvc.perform(post("/login")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "email": "admin@fpt.com",
								  "password": "FPTcebu123"
								}
								"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.token").isNotEmpty())
				.andExpect(jsonPath("$.expiresAt").isNotEmpty());
	}

	@Test
	void fiveConsecutiveWrongPasswordsLockAccountForFifteenMinutes() throws Exception {
		String email = UUID.randomUUID() + "@fpt.com";
		register(email, "FPTcebu123");

		for (int attempt = 0; attempt < 5; attempt++) {
			login(email, "WrongPass123").andExpect(status().isUnauthorized());
		}

		User lockedUser = userRepository.findByEmail(email).orElseThrow();
		org.junit.jupiter.api.Assertions.assertEquals(5, lockedUser.getFailedLoginAttempts());
		org.junit.jupiter.api.Assertions.assertTrue(lockedUser.getLockedUntil().isAfter(LocalDateTime.now()));
		org.junit.jupiter.api.Assertions.assertTrue(
				lockedUser.getLockedUntil().isBefore(LocalDateTime.now().plusMinutes(16)));
		login(email, "FPTcebu123")
				.andExpect(status().isUnauthorized())
				.andExpect(content().string("Invalid email or password"));
	}

	@Test
	void successfulLoginResetsConsecutiveFailedAttempts() throws Exception {
		String email = UUID.randomUUID() + "@fpt.com";
		register(email, "FPTcebu123");

		for (int attempt = 0; attempt < 4; attempt++) {
			login(email, "WrongPass123").andExpect(status().isUnauthorized());
		}

		login(email, "FPTcebu123").andExpect(status().isOk());
		User user = userRepository.findByEmail(email).orElseThrow();
		org.junit.jupiter.api.Assertions.assertEquals(0, user.getFailedLoginAttempts());
		org.junit.jupiter.api.Assertions.assertNull(user.getLockedUntil());
	}

	@Test
	void loginReturnsGenericUnauthorizedForUnknownUser() throws Exception {
		String credentials = """
				{
				  "email": "%s@fpt.com",
				  "password": "FPTcebu123"
				}
				""".formatted(UUID.randomUUID());

		mockMvc.perform(post("/login")
						.contentType(MediaType.APPLICATION_JSON)
						.content(credentials))
				.andExpect(status().isUnauthorized())
				.andExpect(content().string("Invalid email or password"));
	}

	@Test
	void loginReturnsBadRequestForInvalidCredentialsFormat() throws Exception {
		mockMvc.perform(post("/login")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "email": "not-an-email",
								  "password": "FPTcebu123"
								}
								"""))
				.andExpect(status().isBadRequest())
				.andExpect(content().string("Email must be a valid RFC 5322 email address."));
	}

	@Test
	void homeRequiresAuthentication() throws Exception {
		mockMvc.perform(get("/home"))
				.andExpect(status().isFound())
				.andExpect(header().string("Location", "/index.html"));
	}

	@Test
	void indexIsPublicAndServesLoginPage() throws Exception {
		mockMvc.perform(get("/"))
				.andExpect(status().isFound())
				.andExpect(header().string("Location", "/index.html"));

		mockMvc.perform(get("/index.html"))
				.andExpect(status().isOk())
				.andExpect(content().contentTypeCompatibleWith(MediaType.TEXT_HTML))
				.andExpect(content().string(org.hamcrest.Matchers.containsString("Welcome back")))
				.andExpect(content().string(org.hamcrest.Matchers.containsString("Create an account")));
	}

	@Test
	void homeShowsEmailForAuthenticatedUser() throws Exception {
		String email = UUID.randomUUID() + "@fpt.com";
		String credentials = """
				{
				  "email": "%s",
				  "password": "FPTcebu123"
				}
				""".formatted(email);

		mockMvc.perform(post("/register")
						.contentType(MediaType.APPLICATION_JSON)
						.content(credentials))
				.andExpect(status().isCreated());

		var loginResult = mockMvc.perform(post("/login")
						.contentType(MediaType.APPLICATION_JSON)
						.content(credentials))
				.andExpect(status().isOk())
				.andReturn();
		Cookie authCookie = loginResult.getResponse().getCookie("AUTH_TOKEN");
		assertNotNull(authCookie, "Login should set an authentication cookie.");

		mockMvc.perform(get("/home").cookie(authCookie))
				.andExpect(status().isOk())
				.andExpect(header().string("Content-Type", org.hamcrest.Matchers.startsWith("text/html")))
				.andExpect(content().string(org.hamcrest.Matchers.containsString(
						"IF YOU CAN SEE THIS, YOU ARE LOGGED IN SUCCESSFULLY.")))
				.andExpect(content().string(org.hamcrest.Matchers.containsString("Email: " + email)));

		mockMvc.perform(get("/").cookie(authCookie))
				.andExpect(status().isFound())
				.andExpect(header().string("Location", "/home"));
	}

	private void register(String email, String password) throws Exception {
		mockMvc.perform(post("/register")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"email":"%s","password":"%s"}
								""".formatted(email, password)))
				.andExpect(status().isCreated());
	}

	private org.springframework.test.web.servlet.ResultActions login(String email, String password)
			throws Exception {
		return mockMvc.perform(post("/login")
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"email":"%s","password":"%s"}
						""".formatted(email, password)));
	}
}
