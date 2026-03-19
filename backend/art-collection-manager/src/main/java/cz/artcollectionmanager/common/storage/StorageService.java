package cz.artcollectionmanager.common.storage;

import cz.artcollectionmanager.config.StorageProperties;
import lombok.RequiredArgsConstructor;
import net.coobird.thumbnailator.Thumbnails;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.LinkedHashMap;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class StorageService {

    private final S3Client s3Client;
    private final StorageProperties props;

    /**
     * Uploads the original file and generates all requested variants using Thumbnailator.
     *
     * S3 key structure:
     *   {baseKey}/original          — original file
     *   {baseKey}/variants/{name}   — each generated variant
     *
     * @param baseKey     S3 key prefix, e.g. "photos/{itemId}/{photoId}"
     * @param input       raw input stream of the uploaded file
     * @param contentType MIME type of the uploaded file
     * @param variants    map of variant name → max dimension in pixels, e.g. {"thumb": 300, "md": 800}
     * @return map of variant name → full public URL, including an "original" entry
     */
    public Map<String, String> uploadWithVariants(
            String baseKey,
            InputStream input,
            String contentType,
            Map<String, Integer> variants
    ) throws IOException {
        byte[] originalBytes = input.readAllBytes();

        String originalKey = baseKey + "/original";
        upload(originalKey, originalBytes, contentType);

        Map<String, String> result = new LinkedHashMap<>();
        result.put("original", publicUrl(originalKey));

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

            String variantKey = baseKey + "/variants/" + variantName;
            upload(variantKey, out.toByteArray(), "image/jpeg");
            result.put(variantName, publicUrl(variantKey));
        }

        return result;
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

    private String publicUrl(String key) {
        return props.getPublicUrl() + "/" + props.getBucket() + "/" + key;
    }
}
