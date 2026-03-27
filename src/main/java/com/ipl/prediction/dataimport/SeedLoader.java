package com.ipl.prediction.dataimport;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ResourceLoader;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;

@Component
public class SeedLoader {

    private final ResourceLoader resourceLoader;
    private final ObjectMapper objectMapper;
    private final String basePath;

    public SeedLoader(
            ResourceLoader resourceLoader,
            ObjectMapper objectMapper,
            @Value("${ipl.import.base-path:seed/ipl2026}") String basePath
    ) {
        this.resourceLoader = resourceLoader;
        this.objectMapper = objectMapper;
        this.basePath = basePath;
    }

    public <T> T load(String fileName, Class<T> targetType) {
        try (InputStream inputStream = resourceLoader.getResource("classpath:" + normalizeBasePath() + "/" + fileName).getInputStream()) {
            return objectMapper.readValue(inputStream, targetType);
        } catch (IOException exception) {
            throw new IllegalStateException("Failed to load seed file: " + fileName, exception);
        }
    }

    public <T> T load(String fileName, TypeReference<T> typeReference) {
        try (InputStream inputStream = resourceLoader.getResource("classpath:" + normalizeBasePath() + "/" + fileName).getInputStream()) {
            return objectMapper.readValue(inputStream, typeReference);
        } catch (IOException exception) {
            throw new IllegalStateException("Failed to load seed file: " + fileName, exception);
        }
    }

    private String normalizeBasePath() {
        return basePath.startsWith("/") ? basePath.substring(1) : basePath;
    }
}