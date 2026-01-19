package com.project.friendly_bill.shared.service;

import java.io.IOException;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
public class CloudinaryUploadService {

    private final Cloudinary cloudinary;

    public CloudinaryUploadService(
            @Value("${cloudinary.cloud-name}") String cloudName,
            @Value("${cloudinary.api-key}") String apiKey,
            @Value("${cloudinary.api-secret}") String apiSecret) {
        this.cloudinary = new Cloudinary(ObjectUtils.asMap(
                "cloud_name", cloudName,
                "api_key", apiKey,
                "api_secret", apiSecret));
    }

    @SuppressWarnings("unchecked")
    public String upload(MultipartFile file, String folder) throws IOException {
        String contentType = file.getContentType() == null ? "" : file.getContentType();
        if (!contentType.startsWith("image/") && !"application/pdf".equals(contentType)) {
            throw new IllegalArgumentException("Only images and PDF are allowed");
        }
        if (file.getSize() > 10 * 1024 * 1024) {
            throw new IllegalArgumentException("File too large (max 10MB)");
        }

        Map<String, Object> options = ObjectUtils.asMap(
                "folder", folder == null ? "friendly-bill/chat" : folder,
                "resource_type", "auto");

        Map<?, ?> upload = cloudinary.uploader().upload(file.getBytes(), options);
        Object url = upload.get("secure_url");
        if (url == null) {
            url = upload.get("url");
        }
        return url != null ? url.toString() : null;
    }
}
