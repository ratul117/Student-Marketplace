package com.marketplace.marketplace_web.media;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

@Service
public class CloudinaryStorageService {
    private static final Logger log = LoggerFactory.getLogger(CloudinaryStorageService.class);
    private final Cloudinary cloudinary;
    private final boolean configured;
    private final String cloudName;
    private final String apiKey;
    private final String apiSecret;

    public CloudinaryStorageService(
            @Value("${cloudinary.cloud-name:}") String cloudName,
            @Value("${cloudinary.api-key:}") String apiKey,
            @Value("${cloudinary.api-secret:}") String apiSecret) {
        this.cloudName = cloudName == null ? "" : cloudName.trim();
        this.apiKey = apiKey == null ? "" : apiKey.trim();
        this.apiSecret = apiSecret == null ? "" : apiSecret.trim();
        boolean hasAnySetting = !blank(cloudName) || !blank(apiKey) || !blank(apiSecret);
        this.configured = !blank(cloudName) && !blank(apiKey) && !blank(apiSecret);
        if (hasAnySetting && !configured) {
            throw new IllegalStateException("Set all three Cloudinary environment variables before enabling cloud uploads.");
        }
        this.cloudinary = configured ? new Cloudinary(ObjectUtils.asMap(
                "cloud_name", cloudName.trim(),
                "api_key", apiKey.trim(),
                "api_secret", apiSecret.trim(),
                "secure", true)) : null;
    }

    public boolean isConfigured() {
        return configured;
    }

    public String upload(MultipartFile file, String folder, String resourceType) {
        if (!configured) throw new IllegalStateException("Cloudinary storage is not configured.");
        try {
            Map<?, ?> result = cloudinary.uploader().upload(file.getBytes(), ObjectUtils.asMap(
                    "folder", folder,
                    "resource_type", resourceType,
                    "unique_filename", true,
                    "use_filename", false));
            Object url = result.get("secure_url");
            if (url == null || url.toString().isBlank()) {
                throw new IllegalStateException("Cloudinary did not return a secure media URL.");
            }
            return url.toString();
        } catch (Exception ex) {
            Throwable cause = ex.getCause() == null ? ex : ex.getCause();
            log.warn("Cloudinary upload failed ({}): {}", cause.getClass().getSimpleName(), redact(cause.getMessage()));
            throw new IllegalStateException("Could not upload media to Cloudinary. Check the Cloudinary settings and free-plan allowance.", ex);
        }
    }

    private String redact(String message) {
        if (message == null) return "No provider error message was returned.";
        String safe = message;
        for (String secret : new String[]{apiSecret, apiKey, cloudName}) {
            if (!blank(secret)) safe = safe.replace(secret, "[redacted]");
        }
        return safe.length() > 500 ? safe.substring(0, 500) : safe;
    }

    private static boolean blank(String value) {
        return value == null || value.isBlank();
    }
}
