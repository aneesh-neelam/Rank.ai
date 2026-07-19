package me.aneeshneelam.platform.rank.ai.immich;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;

import me.aneeshneelam.platform.rank.ai.immich.client.api.AlbumsApi;
import me.aneeshneelam.platform.rank.ai.immich.client.api.AssetsApi;
import me.aneeshneelam.platform.rank.ai.immich.client.api.SearchApi;
import me.aneeshneelam.platform.rank.ai.immich.client.model.AlbumResponseDto;
import me.aneeshneelam.platform.rank.ai.immich.client.model.AssetResponseDto;
import me.aneeshneelam.platform.rank.ai.immich.client.model.AssetTypeEnum;
import me.aneeshneelam.platform.rank.ai.immich.client.model.MetadataSearchDto;
import me.aneeshneelam.platform.rank.ai.immich.client.model.SearchAssetResponseDto;
import me.aneeshneelam.platform.rank.ai.immich.client.model.SearchResponseDto;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ImmichClientTest {

	@Mock
	private AlbumsApi albumsApi;

	@Mock
	private AssetsApi assetsApi;

	@Mock
	private SearchApi searchApi;

	private ImmichClient client() {
		return new ImmichClient(albumsApi, assetsApi, searchApi);
	}

	@Test
	void getAlbumsMapsAllAlbums() {
		when(albumsApi.getAllAlbums(null, null, null, null, null)).thenReturn(List.of(
				new AlbumResponseDto().id(UUID.randomUUID()).albumName("A"),
				new AlbumResponseDto().id(UUID.randomUUID()).albumName("B")));

		List<ImmichAlbum> albums = client().getAlbums();

		assertThat(albums).extracting(ImmichAlbum::albumName).containsExactly("A", "B");
		assertThat(albums).allSatisfy(album -> assertThat(album.assets()).isEmpty());
	}

	@Test
	void getPhotosQueriesOnlyImagesForAlbum() {
		UUID albumId = UUID.randomUUID();
		SearchResponseDto response = new SearchResponseDto().assets(new SearchAssetResponseDto()
				.items(List.of(new AssetResponseDto().id(UUID.randomUUID()).type(AssetTypeEnum.IMAGE)))
				.nextPage(null));
		when(searchApi.searchAssets(any(MetadataSearchDto.class), isNull(), isNull())).thenReturn(response);

		List<ImmichAsset> photos = client().getPhotos(albumId.toString());

		assertThat(photos).hasSize(1);
		assertThat(photos.getFirst().type()).isEqualTo(ImmichAssetType.IMAGE);

		ArgumentCaptor<MetadataSearchDto> captor = ArgumentCaptor.forClass(MetadataSearchDto.class);
		verify(searchApi).searchAssets(captor.capture(), isNull(), isNull());
		MetadataSearchDto query = captor.getValue();
		assertThat(query.getAlbumIds()).containsExactly(albumId);
		assertThat(query.getType()).isEqualTo(AssetTypeEnum.IMAGE);
		assertThat(query.getWithExif()).isTrue();
		assertThat(query.getPage()).isEqualTo(1);
	}

	@Test
	void getPhotosFollowsPagination() {
		UUID albumId = UUID.randomUUID();
		SearchResponseDto page1 = new SearchResponseDto().assets(new SearchAssetResponseDto()
				.items(List.of(new AssetResponseDto().id(UUID.randomUUID()).type(AssetTypeEnum.IMAGE)))
				.nextPage("2"));
		SearchResponseDto page2 = new SearchResponseDto().assets(new SearchAssetResponseDto()
				.items(List.of(new AssetResponseDto().id(UUID.randomUUID()).type(AssetTypeEnum.IMAGE)))
				.nextPage(null));
		when(searchApi.searchAssets(any(MetadataSearchDto.class), isNull(), isNull()))
				.thenReturn(page1, page2);

		List<ImmichAsset> photos = client().getPhotos(albumId.toString());

		assertThat(photos).hasSize(2);
	}

	@Test
	void getAlbumIncludesPhotos() {
		UUID albumId = UUID.randomUUID();
		when(albumsApi.getAlbumInfo(eq(albumId), isNull(), isNull()))
				.thenReturn(new AlbumResponseDto().id(albumId).albumName("Trip"));
		when(searchApi.searchAssets(any(MetadataSearchDto.class), isNull(), isNull()))
				.thenReturn(new SearchResponseDto().assets(new SearchAssetResponseDto()
						.items(List.of(new AssetResponseDto().id(UUID.randomUUID()).type(AssetTypeEnum.IMAGE)))
						.nextPage(null)));

		ImmichAlbum album = client().getAlbum(albumId.toString());

		assertThat(album.albumName()).isEqualTo("Trip");
		assertThat(album.assets()).hasSize(1);
	}

	@Test
	void getPhotoRejectsVideoAssets() {
		UUID assetId = UUID.randomUUID();
		when(assetsApi.getAssetInfo(eq(assetId), isNull(), isNull()))
				.thenReturn(new AssetResponseDto().id(assetId).type(AssetTypeEnum.VIDEO));

		assertThatThrownBy(() -> client().getPhoto(assetId.toString()))
				.isInstanceOf(IllegalArgumentException.class)
				.hasMessageContaining("not a photo");
	}

	@Test
	void getPhotoContentDownloadsOriginalBytes() {
		UUID assetId = UUID.randomUUID();
		byte[] bytes = {1, 2, 3};
		when(assetsApi.getAssetInfo(eq(assetId), isNull(), isNull()))
				.thenReturn(new AssetResponseDto()
						.id(assetId)
						.type(AssetTypeEnum.IMAGE)
						.originalMimeType("image/jpeg"));
		RestClient.ResponseSpec responseSpec = mock(RestClient.ResponseSpec.class);
		when(responseSpec.body(byte[].class)).thenReturn(bytes);
		when(assetsApi.downloadAssetWithResponseSpec(eq(assetId), isNull(), isNull(), isNull()))
				.thenReturn(responseSpec);

		ImmichPhotoContent content = client().getPhotoContent(assetId.toString());

		assertThat(content.assetId()).isEqualTo(assetId.toString());
		assertThat(content.contentType()).isEqualTo(MediaType.IMAGE_JPEG);
		assertThat(content.data()).isEqualTo(bytes);
	}
}
