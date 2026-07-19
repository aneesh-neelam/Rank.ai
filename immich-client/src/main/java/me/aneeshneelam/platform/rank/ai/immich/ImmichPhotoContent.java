package me.aneeshneelam.platform.rank.ai.immich;

import org.springframework.http.MediaType;

public record ImmichPhotoContent(String assetId, MediaType contentType, byte[] data) {
}
