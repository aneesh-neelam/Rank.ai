package me.aneeshneelam.platform.rank.ai.immich;

import java.time.OffsetDateTime;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record ImmichAsset(
		String id,
		ImmichAssetType type,
		String originalFileName,
		String originalMimeType,
		OffsetDateTime fileCreatedAt,
		OffsetDateTime fileModifiedAt,
		OffsetDateTime localDateTime,
		boolean isFavorite,
		boolean isArchived,
		String checksum,
		ImmichExif exifInfo) {
}
