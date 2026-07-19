package me.aneeshneelam.platform.rank.ai.immich;

import java.time.OffsetDateTime;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record ImmichAlbum(
		String id,
		String albumName,
		String description,
		String albumThumbnailAssetId,
		int assetCount,
		OffsetDateTime createdAt,
		OffsetDateTime updatedAt,
		List<ImmichAsset> assets) {
}
