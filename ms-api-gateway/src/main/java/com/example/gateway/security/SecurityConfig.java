package com.example.gateway.security;

import io.jsonwebtoken.Claims;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.SecurityWebFiltersOrder;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.security.web.server.SecurityWebFilterChain;
import org.springframework.web.server.WebFilter;

import java.util.List;

@Configuration
@EnableWebFluxSecurity
public class SecurityConfig {

	private final JwtService jwtService;

	public SecurityConfig(JwtService jwtService) {
		this.jwtService = jwtService;
	}

	@Bean
	public SecurityWebFilterChain securityWebFilterChain(ServerHttpSecurity http) {
		return http.csrf(ServerHttpSecurity.CsrfSpec::disable).httpBasic(ServerHttpSecurity.HttpBasicSpec::disable)
				.formLogin(ServerHttpSecurity.FormLoginSpec::disable)
				.authorizeExchange(exchanges -> exchanges.pathMatchers(HttpMethod.OPTIONS).permitAll()
						.pathMatchers("/api/auth/**", "/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**",
								"/webjars/**")
						.permitAll().anyExchange().authenticated())
				.addFilterAt(jwtWebFilter(), SecurityWebFiltersOrder.AUTHENTICATION).build();
	}

	private WebFilter jwtWebFilter() {
		return (exchange, chain) -> {
			String authHeader = exchange.getRequest().getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
			if (authHeader != null && authHeader.startsWith("Bearer ")) {
				String token = authHeader.substring(7);
				try {
					Claims claims = jwtService.validateAndGetClaims(token);
					String username = claims.getSubject();
					String role = claims.get("role", String.class);

					var auth = new UsernamePasswordAuthenticationToken(username, null,
							List.of(new SimpleGrantedAuthority(role)));
					return chain.filter(exchange).contextWrite(ReactiveSecurityContextHolder.withAuthentication(auth));
				} catch (Exception ignored) {
					// Token inválido o expirado: seguirá sin autenticación y devolverá 401
				}
			}
			return chain.filter(exchange);
		};
	}
}