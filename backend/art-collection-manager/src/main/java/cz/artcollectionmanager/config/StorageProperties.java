package cz.artcollectionmanager.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.time.Duration;

/**
 * Binds all properties prefixed with "app.storage" from application.properties
 * into this class. Spring Boot's relaxed binding automatically maps kebab-case
 * property names (e.g. access-key) to camelCase fields (e.g. accessKey).
 */
@Component
@ConfigurationProperties(prefix = "app.storage")
@Getter
@Setter
public class StorageProperties {
    private String endpoint;
    private String bucket;
    private String accessKey;
    private String secretKey;
    private Duration photoUrlExpiry;
    private Duration documentUrlExpiry;
    private boolean pathStyleAccess = false;
}
