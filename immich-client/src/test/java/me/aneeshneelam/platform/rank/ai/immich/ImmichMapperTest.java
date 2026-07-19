package me.aneeshneelam.platform.rank.ai.immich;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import me.aneeshneelam.platform.rank.ai.immich.client.model.AlbumResponseDto;
import me.aneeshneelam.platform.rank.ai.immich.client.model.AssetResponseDto;
import me.aneeshneelam.platform.rank.ai.immich.client.model.AssetTypeEnum;
import me.aneeshneelam.platform.rank.ai.immich.client.model.ExifResponseDto;

import static org.assertj.core.api.Assertions.assertThat;

class ImmichMapperTest {

	@Test
	void mapsAlbum() {
		UUID albumId = UUID.randomUUID();
		UUID thumbnailId = UUID.randomUUID();
		OffsetDateTime now = OffsetDateTime.now();
		AlbumResponseDto dto = new AlbumResponseDto()
				.id(albumId)
				.albumName("Holidays")
				.description("Trips")
				.albumThumbnailAssetId(thumbnailId)
				.assetCount(3)
				.createdAt(now)
				.updatedAt(now);

		ImmichAlbum album = ImmichMapper.toAlbum(dto, List.of());

		assertThat(album.id()).isEqualTo(albumId.toString());
		assertThat(album.albumName()).isEqualTo("Holidays");
		assertThat(album.description()).isEqualTo("Trips");
		assertThat(album.albumThumbnailAssetId()).isEqualTo(thumbnailId.toString());
		assertThat(album.assetCount()).isEqualTo(3);
		assertThat(album.createdAt()).isEqualTo(now);
		assertThat(album.updatedAt()).isEqualTo(now);
		assertThat(album.assets()).isEmpty();
	}

	@Test
	void mapsAssetWithExif() {
		UUID assetId = UUID.randomUUID();
		OffsetDateTime taken = OffsetDateTime.now().minusDays(1);
		AssetResponseDto dto = new AssetResponseDto()
				.id(assetId)
				.type(AssetTypeEnum.IMAGE)
				.originalFileName("photo.jpg")
				.originalMimeType("image/jpeg")
				.fileCreatedAt(taken)
				.fileModifiedAt(taken)
				.localDateTime(taken)
				.isFavorite(true)
				.isArchived(false)
				.checksum("abc123")
				.exifInfo(new ExifResponseDto()
						.make("Canon")
						.model("EOS R5")
						.fNumber(new BigDecimal("2.8"))
						.iso(200)
						.fileSizeInByte(12345)
						.latitude(new BigDecimal("37.7749"))
						.city("San Francisco"));

		ImmichAsset asset = ImmichMapper.toAsset(dto);

		assertThat(asset.id()).isEqualTo(assetId.toString());
		assertThat(asset.type()).isEqualTo(ImmichAssetType.IMAGE);
		assertThat(asset.originalFileName()).isEqualTo("photo.jpg");
		assertThat(asset.originalMimeType()).isEqualTo("image/jpeg");
		assertThat(asset.isFavorite()).isTrue();
		assertThat(asset.isArchived()).isFalse();
		assertThat(asset.checksum()).isEqualTo("abc123");
		assertThat(asset.exifInfo().make()).isEqualTo("Canon");
		assertThat(asset.exifInfo().model()).isEqualTo("EOS R5");
		assertThat(asset.exifInfo().fNumber()).isEqualTo(2.8);
		assertThat(asset.exifInfo().iso()).isEqualTo(200);
		assertThat(asset.exifInfo().fileSizeInByte()).isEqualTo(12345L);
		assertThat(asset.exifInfo().latitude()).isEqualTo(37.7749);
		assertThat(asset.exifInfo().city()).isEqualTo("San Francisco");
	}

	@Test
	void mapsAssetWithoutExifAndNullBooleans() {
		AssetResponseDto dto = new AssetResponseDto()
				.id(UUID.randomUUID())
				.type(AssetTypeEnum.VIDEO);

		ImmichAsset asset = ImmichMapper.toAsset(dto);

		assertThat(asset.type()).isEqualTo(ImmichAssetType.VIDEO);
		assertThat(asset.isFavorite()).isFalse();
		assertThat(asset.isArchived()).isFalse();
		assertThat(asset.exifInfo()).isNull();
	}

	@Test
	void mapsUnknownAssetTypeToOther() {
		assertThat(ImmichMapper.toAssetType(null)).isEqualTo(ImmichAssetType.OTHER);
		assertThat(ImmichMapper.toAssetType("SOMETHING_NEW")).isEqualTo(ImmichAssetType.OTHER);
		assertThat(ImmichMapper.toAssetType("IMAGE")).isEqualTo(ImmichAssetType.IMAGE);
	}
}
