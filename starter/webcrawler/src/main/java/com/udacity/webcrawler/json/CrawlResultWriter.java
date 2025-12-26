package com.udacity.webcrawler.json;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.io.Writer;
import java.nio.file.Path;
import java.util.Objects;
import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.databind.ObjectMapper;

public final class CrawlResultWriter {
  private final CrawlResult result;

  public CrawlResultWriter(CrawlResult result) {
    this.result = Objects.requireNonNull(result);
  }

  public void write(Path path) {
    // This is here to get rid of the unused variable warning.
      try (Writer writer = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
          write(writer);
      } catch (IOException e) {
          throw new RuntimeException(e);
      }
  }

  public void write(Writer writer) {
      try {
          ObjectMapper objectMapper = new ObjectMapper();
          objectMapper.disable(JsonGenerator.Feature.AUTO_CLOSE_TARGET);
          objectMapper.writeValue(writer, result);
      } catch (IOException e) {
          throw new RuntimeException(e);
      }
  }
}
