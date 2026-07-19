package me.aneeshneelam.platform.rank.ai.immich;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.springframework.http.MediaType;

import me.aneeshneelam.platform.rank.ai.immich.client.api.AlbumsApi;
import me.aneeshneelam.platform.rank.ai.immich.client.api.AssetsApi;
import me.aneeshneelam.platform.rank.ai.immich.client.api.SearchApi;
import me.aneeshneelam.platform.rank.ai.immich.client.model.AssetResponseDto;
import me.aneeshneelam.platform.rank.ai.immich.client.model.AssetTypeEnum;
import me.aneeshneelam.platform.rank.ai.immich.client.model.MetadataSearchDto;
import me.aneeshneelam.platform.rank.ai.immich.client.model.SearchAssetResponseDto;

public class ImmichClient {

	static final int SEARCH_PAGE_SIZE = 1000;

	private final AlbumsApi albumsApi;

	private final AssetsApi assetsApi;

	private final SearchApi searchApi;

	public ImmichClient(AlbumsApi albumsApi, AssetsApi assetsApi, SearchApi searchApi) {
		this.albumsApi = albumsApi;
		this.assetsApi = assetsApi;
		this.searchApi = searchApi;
	}

	public List<ImmichAlbum> getAlbums() {
		return albumsApi.getAllAlbums(null, null, null, null, null).stream()
				.map(dto -> ImmichMapper.toAlbum(dto, List.of()))
				.toList();
	}

	public ImmichAlbum getAlbum(String albumId) {
		var dto = albumsApi.getAlbumInfo(UUID.fromString(albumId), null, null);
		return ImmichMapper.toAlbum(dto, getPhotos(albumId));
	}

	public List<ImmichAsset> getPhotos(String albumId) {
		List<ImmichAsset> photos = new ArrayList<>();
		Integer page = 1;
		while (page != null) {
			MetadataSearchDto query = new MetadataSearchDto()
					.albumIds(List.of(UUID.fromString(albumId)))
					.type(AssetTypeEnum.IMAGE)
					.withExif(true)
					.page(page)
					.size(SEARCH_PAGE_SIZE);
			SearchAssetResponseDto result = searchApi.searchAssets(query, null, null).getAssets();
			if (result == null || result.getItems() == null) {
				break;
			}
			result.getItems().stream().map(ImmichMapper::toAsset).forEach(photos::add);
			page = result.getNextPage() == null ? null : Integer.valueOf(result.getNextPage());
		}
		return photos;
	}

	public ImmichAsset getPhoto(String assetId) {
		return ImmichMapper.toAsset(requirePhoto(assetId));
	}

	public ImmichPhotoContent getPhotoContent(String assetId) {
		AssetResponseDto info = requirePhoto(assetId);
		byte[] data = assetsApi
				.downloadAssetWithResponseSpec(UUID.fromString(assetId), null, null, null)
				.body(byte[].class);
		MediaType contentType = info.getOriginalMimeType() == null
				? MediaType.APPLICATION_OCTET_STREAM
				: MediaType.parseMediaType(info.getOriginalMimeType());
		return new ImmichPhotoContent(assetId, contentType, data);
	}

	private AssetResponseDto requirePhoto(String assetId) {
		AssetResponseDto info = assetsApi.getAssetInfo(UUID.fromString(assetId), null, null);
		if (info.getType() != AssetTypeEnum.IMAGE) {
			throw new IllegalArgumentException(
					"Asset " + assetId + " is not a photo (type: " + info.getType() + ")");
		}
		return info;
	}
}
