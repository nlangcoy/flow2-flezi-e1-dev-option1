package com.fpt.fleziflow2.userregistration.config;

import java.io.IOException;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.builders.WebSecurity;
import org.springframework.security.config.annotation.web.configuration.WebSecurityCustomizer;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.filter.OncePerRequestFilter;

import com.fpt.fleziflow2.userregistration.service.JwtService;

@Configuration
public class SecurityConfig {

	@Bean
	WebSecurityCustomizer webSecurityCustomizer() {
		return (WebSecurity web) -> web.ignoring().requestMatchers("/h2-console/**");
	}

	@Bean
	SecurityFilterChain securityFilterChain(HttpSecurity http, JwtService jwtService) throws Exception {
		OncePerRequestFilter jwtAuthenticationFilter = new OncePerRequestFilter() {
			@Override
			protected void doFilterInternal(
					HttpServletRequest request,
					HttpServletResponse response,
					FilterChain filterChain) throws ServletException, IOException {
				String authorization = request.getHeader("Authorization");
					String token = authorization != null && authorization.startsWith("Bearer ")
							? authorization.substring(7)
							: findAuthCookie(request);
					if (token != null) {
						jwtService.validateToken(token).ifPresent(email ->
								SecurityContextHolder.getContext().setAuthentication(
									new UsernamePasswordAuthenticationToken(
											email, null, AuthorityUtils.createAuthorityList("ROLE_USER"))));
				}
				filterChain.doFilter(request, response);
			}

			private String findAuthCookie(HttpServletRequest request) {
				if (request.getCookies() == null) {
					return null;
				}
				for (jakarta.servlet.http.Cookie cookie : request.getCookies()) {
					if ("AUTH_TOKEN".equals(cookie.getName())) {
						return cookie.getValue();
					}
				}
				return null;
			}
		};

		http
				.authorizeHttpRequests(authorize -> authorize
						.requestMatchers("/", "/index.html", "/register", "/login").permitAll()
						.requestMatchers("/home").permitAll()
						.anyRequest().authenticated())
				.exceptionHandling(exceptionHandling -> exceptionHandling
						.authenticationEntryPoint(
								(HttpServletRequest request, HttpServletResponse response,
										org.springframework.security.core.AuthenticationException exception) ->
										response.sendError(HttpServletResponse.SC_UNAUTHORIZED)))
				.csrf(csrf -> csrf.ignoringRequestMatchers("/register", "/login"));
		http.addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);
		return http.build();
	}

	@Bean
	PasswordEncoder passwordEncoder() {
		return new BCryptPasswordEncoder();
	}
}
