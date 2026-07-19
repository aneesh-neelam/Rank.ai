package me.aneeshneelam.platform.rank.ai.immich;

import java.time.OffsetDateTime;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record ImmichExif(
		OffsetDateTime dateTimeOriginal,
		String make,
		String model,
		String lensModel,
		Double fNumber,
		Double focalLength,
		Integer iso,
		String exposureTime,
		Long fileSizeInByte,
		Integer exifImageWidth,
		Integer exifImageHeight,
		Double latitude,
		Double longitude,
		String city,
		String state,
		String country,
		String description,
		String orientation,
		String timeZone) {
}
