package me.aneeshneelam.platform.rank.ai.immich;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "immich")
public record ImmichProperties(String baseUrl, String apiKey) {
}
