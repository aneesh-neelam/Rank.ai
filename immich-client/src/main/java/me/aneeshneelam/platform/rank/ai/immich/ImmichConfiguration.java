package me.aneeshneelam.platform.rank.ai.immich;

import java.net.http.HttpClient;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.http.client.JdkClientHttpRequestFactory;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.ObjectMapper;

import me.aneeshneelam.platform.rank.ai.immich.client.ApiClient;
import me.aneeshneelam.platform.rank.ai.immich.client.api.AlbumsApi;
import me.aneeshneelam.platform.rank.ai.immich.client.api.AssetsApi;
import me.aneeshneelam.platform.rank.ai.immich.client.api.SearchApi;
import me.aneeshneelam.platform.rank.ai.immich.client.auth.ApiKeyAuth;

@AutoConfiguration
@ConditionalOnProperty(prefix = "immich", name = "base-url")
@EnableConfigurationProperties(ImmichProperties.class)
class ImmichConfiguration {

	@Bean
	ApiClient immichApiClient(ImmichProperties properties) {
		ApiClient apiClient = createApiClient(apiBasePath(properties.baseUrl()));
		if (properties.apiKey() != null) {
			((ApiKeyAuth) apiClient.getAuthentication("api_key")).setApiKey(properties.apiKey());
		}
		return apiClient;
	}

	@Bean
	ImmichClient immichClient(ApiClient immichApiClient) {
		return new ImmichClient(
				new AlbumsApi(immichApiClient),
				new AssetsApi(immichApiClient),
				new SearchApi(immichApiClient));
	}

	// Immich's Node.js server closes connections carrying the JDK HttpClient's
	// default h2c upgrade headers (pin to HTTP/1.1), and its validation rejects
	// explicit nulls for unset request fields (serialize NON_NULL).
	static ApiClient createApiClient(String basePath) {
		ObjectMapper mapper = ApiClient.createDefaultMapper(null);
		mapper.setSerializationInclusion(JsonInclude.Include.NON_NULL);
		HttpClient httpClient = HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1).build();
		ApiClient apiClient = new ApiClient(
				ApiClient.buildRestClientBuilder(mapper)
						.requestFactory(new JdkClientHttpRequestFactory(httpClient))
						.build(),
				mapper,
				ApiClient.createDefaultDateFormat());
		apiClient.setBasePath(basePath);
		return apiClient;
	}

	static String apiBasePath(String baseUrl) {
		String url = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
		return url.endsWith("/api") ? url : url + "/api";
	}
}
