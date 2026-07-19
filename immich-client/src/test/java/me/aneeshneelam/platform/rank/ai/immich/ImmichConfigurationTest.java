package me.aneeshneelam.platform.rank.ai.immich;

import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import me.aneeshneelam.platform.rank.ai.immich.client.ApiClient;

import static org.assertj.core.api.Assertions.assertThat;

class ImmichConfigurationTest {

	private final ApplicationContextRunner runner = new ApplicationContextRunner()
			.withConfiguration(AutoConfigurations.of(ImmichConfiguration.class));

	@Test
	void backsOffWithoutBaseUrl() {
		runner.run(context -> assertThat(context).doesNotHaveBean(ImmichClient.class));
	}

	@Test
	void createsClientWithBaseUrl() {
		runner.withPropertyValues(
						"immich.base-url=http://immich.example:2283",
						"immich.api-key=secret")
				.run(context -> {
					assertThat(context).hasSingleBean(ImmichClient.class);
					assertThat(context.getBean(ApiClient.class).getBasePath())
							.isEqualTo("http://immich.example:2283/api");
				});
	}

	@Test
	void normalizesBasePath() {
		assertThat(ImmichConfiguration.apiBasePath("http://host:2283")).isEqualTo("http://host:2283/api");
		assertThat(ImmichConfiguration.apiBasePath("http://host:2283/")).isEqualTo("http://host:2283/api");
		assertThat(ImmichConfiguration.apiBasePath("http://host:2283/api")).isEqualTo("http://host:2283/api");
	}
}
