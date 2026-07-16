package me.aneeshneelam.platform.rank.ai;

import com.redis.testcontainers.RedisContainer;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.test.context.DynamicPropertyRegistrar;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.rabbitmq.RabbitMQContainer;
import org.testcontainers.utility.DockerImageName;

@TestConfiguration(proxyBeanMethods = false)
class TestcontainersConfiguration {

	@Bean
	@ServiceConnection
	PostgreSQLContainer pgvectorContainer() {
		return new PostgreSQLContainer(DockerImageName.parse("pgvector/pgvector:0.8.5-pg18-trixie"));
	}

	@Bean
	@ServiceConnection
	RabbitMQContainer rabbitContainer() {
		return new RabbitMQContainer(DockerImageName.parse("rabbitmq:4.3.2-management"));
	}

	@Bean
	@ServiceConnection(name = "redis")
	RedisContainer redisStackContainer() {
		return new RedisContainer(DockerImageName.parse("redis:8.8.0-trixie"));
	}

	// Spring AI's Redis chat memory auto-configuration connects via its own
	// spring.ai.chat.memory.redis.* properties and does not support @ServiceConnection.
	@Bean
	DynamicPropertyRegistrar redisChatMemoryProperties(GenericContainer<?> redisStackContainer) {
		return registry -> {
			registry.add("spring.ai.chat.memory.redis.host", redisStackContainer::getHost);
			registry.add("spring.ai.chat.memory.redis.port", () -> redisStackContainer.getMappedPort(6379));
		};
	}

}
