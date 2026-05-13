package cz.artcollectionmanager.common.storage;

import cz.artcollectionmanager.config.StorageProperties;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import net.coobird.thumbnailator.Thumbnails;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.GetObjectPresignRequest;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.time.Duration;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class StorageService {

    private final S3Client s3Client;
    private final S3Presigner s3Presigner;
    @Getter
    private final StorageProperties props;

    /**
     * Uploads the original file and generates all requested variants using Thumbnailator.
     * S3 key structure:
     *   {baseKey}/original          — original file
     *   {baseKey}/variants/{name}   — each generated variant
     *
     * @param baseKey     S3 key prefix, e.g. "photos/{itemId}/{photoId}"
     * @param input       raw input stream of the uploaded file
     * @param contentType MIME type of the uploaded file
     * @param variants    map of variant name → max dimension in pixels, e.g. {"thumb": 300, "md": 800}
     */
    public void uploadWithVariants(
            String baseKey,
            InputStream input,
            String contentType,
            Map<String, Integer> variants
    ) throws IOException {
        byte[] originalBytes = input.readAllBytes();

        upload(baseKey + "/original", originalBytes, contentType);

        for (Map.Entry<String, Integer> entry : variants.entrySet()) {
            String variantName = entry.getKey();
            int maxDimension = entry.getValue();

            ByteArrayOutputStream out = new ByteArrayOutputStream();
            Thumbnails.of(new ByteArrayInputStream(originalBytes))
                    .size(maxDimension, maxDimension)
                    .keepAspectRatio(true)
                    .outputQuality(0.85)
                    .outputFormat("jpg")
                    .toOutputStream(out);

            upload(baseKey + "/variants/" + variantName, out.toByteArray(), "image/jpeg");
        }
    }

    /**
     * Deletes the original and all variant objects for a given base key.
     */
    public void deleteWithVariants(String baseKey, Iterable<String> variantNames) {
        delete(baseKey + "/original");
        for (String variant : variantNames) {
            delete(baseKey + "/variants/" + variant);
        }
    }

    /**
     * Uploads a single file (no variants). Sets Content-Disposition so presigned URLs
     * instruct the browser to download the file under the given fileName.
     */
    public void uploadFile(String key, InputStream input, String contentType, String fileName) throws IOException {
        byte[] bytes = input.readAllBytes();
        s3Client.putObject(
                PutObjectRequest.builder()
                        .bucket(props.getBucket())
                        .key(key)
                        .contentType(contentType)
                        .contentDisposition("attachment; filename=\"" + fileName + "\"")
                        .contentLength((long) bytes.length)
                        .build(),
                RequestBody.fromBytes(bytes)
        );
    }

    /**
     * Deletes a single file. Used for documents.
     */
    public void deleteFile(String key) {
        delete(key);
    }

    /**
     * Generates a time-limited presigned GET URL for a private S3 object.
     */
    public String generatePresignedUrl(String key, Duration expiry) {
        GetObjectPresignRequest request = GetObjectPresignRequest.builder()
                .signatureDuration(expiry)
                .getObjectRequest(r -> r.bucket(props.getBucket()).key(key))
                .build();
        return s3Presigner.presignGetObject(request).url().toString();
    }

    /**
     * Generates a presigned GET URL that forces the browser to download the file
     * by overriding Content-Disposition via the response-content-disposition query parameter.
     * Expiry is taken from {@code app.storage.photo-url-expiry}.
     */
    public String generatePresignedDownloadUrl(String key, String fileName) {
        GetObjectPresignRequest request = GetObjectPresignRequest.builder()
                .signatureDuration(props.getPhotoUrlExpiry())
                .getObjectRequest(r -> r
                        .bucket(props.getBucket())
                        .key(key)
                        .responseContentDisposition("attachment; filename=\"" + fileName + "\""))
                .build();
        return s3Presigner.presignGetObject(request).url().toString();
    }

    private void upload(String key, byte[] bytes, String contentType) {
        s3Client.putObject(
                PutObjectRequest.builder()
                        .bucket(props.getBucket())
                        .key(key)
                        .contentType(contentType)
                        .contentLength((long) bytes.length)
                        .build(),
                RequestBody.fromBytes(bytes)
        );
    }

    private void delete(String key) {
        s3Client.deleteObject(
                DeleteObjectRequest.builder()
                        .bucket(props.getBucket())
                        .key(key)
                        .build()
        );
    }
}
