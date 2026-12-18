package com.fpt.fleziflow2.userregistration.controller;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.net.URI;

import org.springframework.core.io.ClassPathResource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class SiteController {

	private final ClassPathResource landingPage = new ClassPathResource("static/landing.html");

	@GetMapping("/")
	public ResponseEntity<Void> index(Authentication authentication) {
		return ResponseEntity.status(HttpStatus.FOUND)
				.location(URI.create(isAuthenticated(authentication) ? "/home" : "/index.html"))
				.build();
	}

	@GetMapping(value = "/home", produces = MediaType.TEXT_HTML_VALUE)
	public ResponseEntity<String> home(Authentication authentication) throws IOException {
		if (!isAuthenticated(authentication)) {
			return ResponseEntity.status(HttpStatus.FOUND)
					.location(URI.create("/index.html"))
					.build();
		}

		String page = landingPage.getContentAsString(StandardCharsets.UTF_8)
				.replace("{{email}}", escapeHtml(authentication.getName()));
		return ResponseEntity.ok().contentType(MediaType.TEXT_HTML).body(page);
	}

	private boolean isAuthenticated(Authentication authentication) {
		return authentication != null
				&& authentication.isAuthenticated()
				&& !(authentication instanceof AnonymousAuthenticationToken);
	}

	private String escapeHtml(String value) {
		return value.replace("&", "&amp;")
				.replace("<", "&lt;")
				.replace(">", "&gt;")
				.replace("\"", "&quot;")
				.replace("'", "&#39;");
	}
}
