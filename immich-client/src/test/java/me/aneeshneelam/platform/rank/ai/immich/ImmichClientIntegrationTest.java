package me.aneeshneelam.platform.rank.ai.immich;

import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.net.http.HttpClient;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import javax.imageio.ImageIO;

import org.springframework.core.io.FileSystemResource;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.Network;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

import com.redis.testcontainers.RedisContainer;

import me.aneeshneelam.platform.rank.ai.immich.client.ApiClient;
import me.aneeshneelam.platform.rank.ai.immich.client.api.AlbumsApi;
import me.aneeshneelam.platform.rank.ai.immich.client.api.ApiKeysApi;
import me.aneeshneelam.platform.rank.ai.immich.client.api.AssetsApi;
import me.aneeshneelam.platform.rank.ai.immich.client.api.AuthenticationApi;
import me.aneeshneelam.platform.rank.ai.immich.client.api.SearchApi;
import me.aneeshneelam.platform.rank.ai.immich.client.auth.ApiKeyAuth;
import me.aneeshneelam.platform.rank.ai.immich.client.model.ApiKeyCreateDto;
import me.aneeshneelam.platform.rank.ai.immich.client.model.AssetMediaResponseDto;
import me.aneeshneelam.platform.rank.ai.immich.client.model.CreateAlbumDto;
import me.aneeshneelam.platform.rank.ai.immich.client.model.LoginCredentialDto;
import me.aneeshneelam.platform.rank.ai.immich.client.model.Permission;
import me.aneeshneelam.platform.rank.ai.immich.client.model.SignUpDto;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.awaitility.Awaitility.await;

/**
 * Covers only the use-cases this module exposes through {@link ImmichClient}: listing
 * albums, listing the photos of an album (videos excluded), fetching a photo with its
 * metadata, and downloading the original photo bytes.
 */
@Testcontainers(disabledWithoutDocker = true)
class ImmichClientIntegrationTest {

	static final String ADMIN_EMAIL = "admin@example.com";

	static final String ADMIN_PASSWORD = "integration-test-password";

	static final Network NETWORK = Network.newNetwork();

	static PostgreSQLContainer pgvectorContainer() {
		return new PostgreSQLContainer(DockerImageName.parse("pgvector/pgvector:0.8.5-pg18-trixie"));
	}

	static RedisContainer redisStackContainer() {
		return new RedisContainer(DockerImageName.parse("redis:8.8.0-trixie"));
	}

	@Container
	static final PostgreSQLContainer POSTGRES = pgvectorContainer()
			.withNetwork(NETWORK)
			.withNetworkAliases("database");

	@Container
	static final RedisContainer REDIS = redisStackContainer()
			.withNetwork(NETWORK)
			.withNetworkAliases("redis");

	@Container
	static final GenericContainer<?> IMMICH = new GenericContainer<>("ghcr.io/immich-app/immich-server:v3.0.3")
			.withNetwork(NETWORK)
			.dependsOn(POSTGRES, REDIS)
			.withEnv("DB_HOSTNAME", "database")
			.withEnv("DB_USERNAME", POSTGRES.getUsername())
			.withEnv("DB_PASSWORD", POSTGRES.getPassword())
			.withEnv("DB_DATABASE_NAME", POSTGRES.getDatabaseName())
			.withEnv("DB_VECTOR_EXTENSION", "pgvector")
			.withEnv("REDIS_HOSTNAME", "redis")
			.withEnv("IMMICH_MACHINE_LEARNING_ENABLED", "false")
			.withTmpFs(java.util.Map.of("/data", "rw"))
			.withExposedPorts(2283)
			.waitingFor(Wait.forLogMessage(".*Immich Microservices is running.*", 1)
					.withStartupTimeout(Duration.ofMinutes(5)));

	static ImmichClient immichClient;

	static byte[] photoBytes;

	static String photoAssetId;

	static String videoAssetId;

	static String albumId;

	@TempDir
	static Path tempDir;

	@BeforeAll
	static void setUp() throws IOException {
		String baseUrl = "http://" + IMMICH.getHost() + ":" + IMMICH.getMappedPort(2283);

		ApiClient bootstrapClient = ImmichConfiguration.createApiClient(baseUrl + "/api");

		AuthenticationApi authenticationApi = new AuthenticationApi(bootstrapClient);
		authenticationApi.signUpAdmin(new SignUpDto()
				.email(ADMIN_EMAIL)
				.password(ADMIN_PASSWORD)
				.name("Integration Test Admin"));
		String accessToken = authenticationApi
				.login(new LoginCredentialDto().email(ADMIN_EMAIL).password(ADMIN_PASSWORD))
				.getAccessToken();
		bootstrapClient.setBearerToken(accessToken);

		String apiKey = new ApiKeysApi(bootstrapClient)
				.createApiKey(new ApiKeyCreateDto()
						.name("integration-test")
						.permissions(List.of(Permission.ALL)))
				.getSecret();

		photoAssetId = upload(baseUrl, accessToken, writeTestPhoto());
		videoAssetId = upload(baseUrl, accessToken, writeTestVideo());

		albumId = new AlbumsApi(bootstrapClient)
				.createAlbum(new CreateAlbumDto()
						.albumName("Integration Test Album")
						.description("Albums under integration test")
						.assetIds(List.of(UUID.fromString(photoAssetId), UUID.fromString(videoAssetId))))
				.getId()
				.toString();

		ApiClient apiKeyClient = ImmichConfiguration.createApiClient(baseUrl + "/api");
		((ApiKeyAuth) apiKeyClient.getAuthentication("api_key")).setApiKey(apiKey);
		immichClient = new ImmichClient(
				new AlbumsApi(apiKeyClient),
				new AssetsApi(apiKeyClient),
				new SearchApi(apiKeyClient));
	}

	// The generated client serializes OffsetDateTime multipart parts as quoted JSON,
	// which Immich's validation rejects, so upload with a plain multipart request.
	private static String upload(String baseUrl, String accessToken, File file) {
		String timestamp = OffsetDateTime.now().truncatedTo(java.time.temporal.ChronoUnit.SECONDS)
				.format(java.time.format.DateTimeFormatter.ISO_OFFSET_DATE_TIME);
		MultiValueMap<String, Object> form = new LinkedMultiValueMap<>();
		form.add("assetData", new FileSystemResource(file));
		form.add("fileCreatedAt", timestamp);
		form.add("fileModifiedAt", timestamp);
		form.add("filename", file.getName());
		AssetMediaResponseDto response = RestClient.builder()
				.requestFactory(new JdkClientHttpRequestFactory(
						HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1).build()))
				.build()
				.post()
				.uri(baseUrl + "/api/assets")
				.header("Authorization", "Bearer " + accessToken)
				.contentType(MediaType.MULTIPART_FORM_DATA)
				.body(form)
				.retrieve()
				.body(AssetMediaResponseDto.class);
		return response.getId().toString();
	}

	private static File writeTestPhoto() throws IOException {
		BufferedImage image = new BufferedImage(64, 64, BufferedImage.TYPE_INT_RGB);
		for (int x = 0; x < 64; x++) {
			for (int y = 0; y < 64; y++) {
				image.setRGB(x, y, (x * 4) << 16 | (y * 4) << 8);
			}
		}
		File file = tempDir.resolve("test-photo.jpg").toFile();
		ImageIO.write(image, "jpg", file);
		photoBytes = Files.readAllBytes(file.toPath());
		return file;
	}

	private static File writeTestVideo() throws IOException {
		File file = tempDir.resolve("test-video.mp4").toFile();
		try (var stream = ImmichClientIntegrationTest.class.getResourceAsStream("/test-video.mp4")) {
			Files.copy(stream, file.toPath());
		}
		return file;
	}

	@Test
	void listsAlbums() {
		List<ImmichAlbum> albums = immichClient.getAlbums();

		assertThat(albums).hasSize(1);
		ImmichAlbum album = albums.getFirst();
		assertThat(album.id()).isEqualTo(albumId);
		assertThat(album.albumName()).isEqualTo("Integration Test Album");
		assertThat(album.assetCount()).isEqualTo(2);
	}

	@Test
	void listsOnlyPhotosOfAlbum() {
		List<ImmichAsset> photos = immichClient.getPhotos(albumId);

		assertThat(photos).hasSize(1);
		ImmichAsset photo = photos.getFirst();
		assertThat(photo.id()).isEqualTo(photoAssetId);
		assertThat(photo.type()).isEqualTo(ImmichAssetType.IMAGE);
	}

	@Test
	void getAlbumIncludesOnlyPhotos() {
		ImmichAlbum album = immichClient.getAlbum(albumId);

		assertThat(album.albumName()).isEqualTo("Integration Test Album");
		assertThat(album.assetCount()).isEqualTo(2);
		assertThat(album.assets()).hasSize(1);
		assertThat(album.assets().getFirst().id()).isEqualTo(photoAssetId);
	}

	@Test
	void getsPhotoWithMetadata() {
		ImmichAsset photo = immichClient.getPhoto(photoAssetId);

		assertThat(photo.id()).isEqualTo(photoAssetId);
		assertThat(photo.type()).isEqualTo(ImmichAssetType.IMAGE);
		assertThat(photo.originalFileName()).isEqualTo("test-photo.jpg");
		assertThat(photo.originalMimeType()).isEqualTo("image/jpeg");
		assertThat(photo.checksum()).isNotBlank();
		assertThat(photo.fileCreatedAt()).isNotNull();

		// Exif rows are written by the async metadata-extraction job.
		await().atMost(Duration.ofMinutes(2)).untilAsserted(() -> {
			ImmichExif exif = immichClient.getPhoto(photoAssetId).exifInfo();
			assertThat(exif).isNotNull();
			assertThat(exif.fileSizeInByte()).isEqualTo((long) photoBytes.length);
			assertThat(exif.exifImageWidth()).isEqualTo(64);
			assertThat(exif.exifImageHeight()).isEqualTo(64);
		});
	}

	@Test
	void rejectsVideoAsPhoto() {
		assertThatThrownBy(() -> immichClient.getPhoto(videoAssetId))
				.isInstanceOf(IllegalArgumentException.class)
				.hasMessageContaining("not a photo");
	}

	@Test
	void downloadsOriginalPhotoBytes() {
		ImmichPhotoContent content = immichClient.getPhotoContent(photoAssetId);

		assertThat(content.assetId()).isEqualTo(photoAssetId);
		assertThat(content.contentType().toString()).startsWith("image/jpeg");
		assertThat(content.data()).isEqualTo(photoBytes);
	}
}
