package com.fpt.fleziflow2.userregistration.service;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.stereotype.Service;

@Service
public class JwtService {

	private static final Duration TOKEN_LIFETIME = Duration.ofHours(1);
	private static final String HEADER_JSON = "{\"alg\":\"HS256\",\"typ\":\"JWT\"}";
	private static final String JWT_HEADER = encode(HEADER_JSON);
	private static final Pattern CLAIMS_PATTERN = Pattern.compile(
			"\\{\"sub\":\"((?:\\\\.|[^\"\\\\])*)\",\"iat\":([0-9]+),\"exp\":([0-9]+)\\}");

	private final SecretKeySpec signingKey;

	public JwtService() {
		byte[] keyBytes = new byte[32];
		new SecureRandom().nextBytes(keyBytes);
		this.signingKey = new SecretKeySpec(keyBytes, "HmacSHA256");
	}

	public Map<String, String> createToken(String subject) {
		Instant issuedAt = Instant.now();
		Instant expiresAt = issuedAt.plus(TOKEN_LIFETIME);
		String claims = "{\"sub\":" + jsonString(subject)
				+ ",\"iat\":" + issuedAt.getEpochSecond()
				+ ",\"exp\":" + expiresAt.getEpochSecond() + "}";
		String unsignedToken = JWT_HEADER + "." + encode(claims);
		String token = unsignedToken + "." + encode(sign(unsignedToken));

		return Map.of("token", token, "expiresAt", expiresAt.toString());
	}

	public Optional<String> validateToken(String token) {
		if (token == null) {
			return Optional.empty();
		}

		String[] parts = token.split("\\.", -1);
		if (parts.length != 3 || !JWT_HEADER.equals(parts[0])) {
			return Optional.empty();
		}

		try {
			String unsignedToken = parts[0] + "." + parts[1];
			byte[] suppliedSignature = Base64.getUrlDecoder().decode(parts[2]);
			if (!MessageDigest.isEqual(suppliedSignature, sign(unsignedToken))) {
				return Optional.empty();
			}

			String claims = new String(Base64.getUrlDecoder().decode(parts[1]), StandardCharsets.UTF_8);
			Matcher matcher = CLAIMS_PATTERN.matcher(claims);
			if (!matcher.matches() || Long.parseLong(matcher.group(3)) <= Instant.now().getEpochSecond()) {
				return Optional.empty();
			}
			return Optional.of(decodeJsonString(matcher.group(1)));
		} catch (IllegalArgumentException exception) {
			return Optional.empty();
		}
	}

	private static String jsonString(String value) {
		StringBuilder escaped = new StringBuilder("\"");
		for (char character : value.toCharArray()) {
			switch (character) {
				case '"' -> escaped.append("\\\"");
				case '\\' -> escaped.append("\\\\");
				case '\b' -> escaped.append("\\b");
				case '\f' -> escaped.append("\\f");
				case '\n' -> escaped.append("\\n");
				case '\r' -> escaped.append("\\r");
				case '\t' -> escaped.append("\\t");
				default -> {
					if (character < 0x20) {
						escaped.append("\\u");
						String hex = Integer.toHexString(character);
						escaped.append("0".repeat(4 - hex.length())).append(hex);
					} else {
						escaped.append(character);
					}
				}
			}
		}
		return escaped.append('"').toString();
	}

	private static String decodeJsonString(String value) {
		StringBuilder decoded = new StringBuilder();
		for (int index = 0; index < value.length(); index++) {
			char character = value.charAt(index);
			if (character != '\\') {
				decoded.append(character);
				continue;
			}

			char escaped = value.charAt(++index);
			switch (escaped) {
				case '"', '\\', '/' -> decoded.append(escaped);
				case 'b' -> decoded.append('\b');
				case 'f' -> decoded.append('\f');
				case 'n' -> decoded.append('\n');
				case 'r' -> decoded.append('\r');
				case 't' -> decoded.append('\t');
				case 'u' -> {
					decoded.append((char) Integer.parseInt(value.substring(index + 1, index + 5), 16));
					index += 4;
				}
				default -> throw new IllegalArgumentException("Invalid JSON escape.");
			}
		}
		return decoded.toString();
	}

	private byte[] sign(String value) {
		try {
			Mac mac = Mac.getInstance("HmacSHA256");
			mac.init(signingKey);
			return mac.doFinal(value.getBytes(StandardCharsets.US_ASCII));
		} catch (GeneralSecurityException exception) {
			throw new IllegalStateException("Could not sign JWT.", exception);
		}
	}

	private static String encode(String value) {
		return Base64.getUrlEncoder().withoutPadding()
				.encodeToString(value.getBytes(StandardCharsets.UTF_8));
	}

	private static String encode(byte[] value) {
		return Base64.getUrlEncoder().withoutPadding().encodeToString(value);
	}
}
