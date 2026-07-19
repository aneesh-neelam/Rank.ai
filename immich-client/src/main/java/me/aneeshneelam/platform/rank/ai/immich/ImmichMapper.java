package me.aneeshneelam.platform.rank.ai.immich;

import java.math.BigDecimal;
import java.util.List;

import me.aneeshneelam.platform.rank.ai.immich.client.model.AlbumResponseDto;
import me.aneeshneelam.platform.rank.ai.immich.client.model.AssetResponseDto;
import me.aneeshneelam.platform.rank.ai.immich.client.model.ExifResponseDto;

final class ImmichMapper {

	private ImmichMapper() {
	}

	static ImmichAlbum toAlbum(AlbumResponseDto dto, List<ImmichAsset> assets) {
		return new ImmichAlbum(
				dto.getId() == null ? null : dto.getId().toString(),
				dto.getAlbumName(),
				dto.getDescription(),
				dto.getAlbumThumbnailAssetId() == null ? null : dto.getAlbumThumbnailAssetId().toString(),
				dto.getAssetCount() == null ? 0 : dto.getAssetCount(),
				dto.getCreatedAt(),
				dto.getUpdatedAt(),
				assets);
	}

	static ImmichAsset toAsset(AssetResponseDto dto) {
		return new ImmichAsset(
				dto.getId() == null ? null : dto.getId().toString(),
				toAssetType(dto.getType() == null ? null : dto.getType().getValue()),
				dto.getOriginalFileName(),
				dto.getOriginalMimeType(),
				dto.getFileCreatedAt(),
				dto.getFileModifiedAt(),
				dto.getLocalDateTime(),
				Boolean.TRUE.equals(dto.getIsFavorite()),
				Boolean.TRUE.equals(dto.getIsArchived()),
				dto.getChecksum(),
				toExif(dto.getExifInfo()));
	}

	static ImmichExif toExif(ExifResponseDto dto) {
		if (dto == null) {
			return null;
		}
		return new ImmichExif(
				dto.getDateTimeOriginal(),
				dto.getMake(),
				dto.getModel(),
				dto.getLensModel(),
				toDouble(dto.getfNumber()),
				toDouble(dto.getFocalLength()),
				dto.getIso(),
				dto.getExposureTime(),
				dto.getFileSizeInByte() == null ? null : dto.getFileSizeInByte().longValue(),
				dto.getExifImageWidth(),
				dto.getExifImageHeight(),
				toDouble(dto.getLatitude()),
				toDouble(dto.getLongitude()),
				dto.getCity(),
				dto.getState(),
				dto.getCountry(),
				dto.getDescription(),
				dto.getOrientation(),
				dto.getTimeZone());
	}

	static ImmichAssetType toAssetType(String value) {
		if (value == null) {
			return ImmichAssetType.OTHER;
		}
		try {
			return ImmichAssetType.valueOf(value);
		}
		catch (IllegalArgumentException e) {
			return ImmichAssetType.OTHER;
		}
	}

	private static Double toDouble(BigDecimal value) {
		return value == null ? null : value.doubleValue();
	}
}
