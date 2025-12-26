package com.udacity.webcrawler.json;

import java.io.Reader;
import java.nio.file.Path;
import java.util.Objects;
import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

public final class ConfigurationLoader {

    private final Path path;

    public ConfigurationLoader(Path path) {
        this.path = Objects.requireNonNull(path);
    }

    public CrawlerConfiguration load() {
        try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            return read(reader);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    public static CrawlerConfiguration read(Reader reader) {
        try {
            ObjectMapper objectMapper = new ObjectMapper();
            objectMapper.disable(JsonParser.Feature.AUTO_CLOSE_SOURCE);
            CrawlerConfiguration.Builder builder =
                    objectMapper.readValue(reader, CrawlerConfiguration.Builder.class);
            return builder.build();
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }
}
