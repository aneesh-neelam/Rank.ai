package me.aneeshneelam.platform.rank.ai;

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
		return new PostgreSQLContainer(DockerImageName.parse("pgvector/pgvector:pg16"));
	}

	@Bean
	@ServiceConnection
	RabbitMQContainer rabbitContainer() {
		return new RabbitMQContainer(DockerImageName.parse("rabbitmq:latest"));
	}

	@Bean
	@ServiceConnection(name = "redis")
	GenericContainer<?> redisStackContainer() {
		return new GenericContainer<>(DockerImageName.parse("redis/redis-stack:latest")).withExposedPorts(6379);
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
