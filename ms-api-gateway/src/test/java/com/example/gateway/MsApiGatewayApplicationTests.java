package com.example.gateway;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.cloud.gateway.filter.ratelimit.RedisRateLimiter;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.reactive.server.WebTestClient;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
		"spring.cloud.gateway.routes[0].id=pedidos-test", "spring.cloud.gateway.routes[0].uri=http://localhost:8083",
		"spring.cloud.gateway.routes[0].predicates[0]=Path=/api/orders/**" })
class MsApiGatewayApplicationTests {

	@LocalServerPort
	private int port;

	private WebTestClient webTestClient;

	@MockitoBean
	private LettuceConnectionFactory redisConnectionFactory;

	@MockitoBean
	private RedisRateLimiter redisRateLimiter;

	@BeforeEach
	void setUp() {
		this.webTestClient = WebTestClient.bindToServer().baseUrl("http://localhost:" + port).build();
	}

	@Test
	void contextLoads() {
	}

	@Test
	void deberiaDevolver401CuandoNoHayAutenticacion() {
		webTestClient.get().uri("/api/orders/123").exchange().expectStatus().isUnauthorized();
	}
}
