package com.udacity.webcrawler.main;

import com.google.inject.Guice;
import com.udacity.webcrawler.WebCrawler;
import com.udacity.webcrawler.WebCrawlerModule;
import com.udacity.webcrawler.json.ConfigurationLoader;
import com.udacity.webcrawler.json.CrawlResult;
import com.udacity.webcrawler.json.CrawlResultWriter;
import com.udacity.webcrawler.json.CrawlerConfiguration;
import com.udacity.webcrawler.profiler.Profiler;
import com.udacity.webcrawler.profiler.ProfilerModule;

import javax.inject.Inject;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Objects;

public final class WebCrawlerMain {

    private final CrawlerConfiguration config;

    private WebCrawlerMain(CrawlerConfiguration config) {
        this.config = Objects.requireNonNull(config);
    }

    @Inject
    private WebCrawler crawler;

    @Inject
    private Profiler profiler;

    private void run() throws Exception {
        Guice.createInjector(new WebCrawlerModule(config), new ProfilerModule()).injectMembers(this);
        WebCrawler profiledCrawler = profiler.wrap(WebCrawler.class, crawler);

        CrawlResult result = profiledCrawler.crawl(config.getStartPages());
        CrawlResultWriter resultWriter = new CrawlResultWriter(result);

        String resultPath = config.getResultPath();
        if (resultPath != null && !resultPath.isEmpty()) {
            Path path = Paths.get(resultPath);
            resultWriter.write(path);
        } else {
            try (Writer writer = new OutputStreamWriter(System.out, StandardCharsets.UTF_8)) {
                resultWriter.write(writer);
                writer.flush();
            }
        }

        String profileOutputPath = config.getProfileOutputPath();
        if (profileOutputPath != null && !profileOutputPath.isEmpty()) {
            profiler.writeData(Paths.get(profileOutputPath));
        } else {
            try (Writer writer = new OutputStreamWriter(System.out, StandardCharsets.UTF_8)) {
                profiler.writeData(writer);
                writer.flush();
            }
        }
    }

    public static void main(String[] args) throws Exception {
        if (args.length != 1) {
            System.out.println("Usage: WebCrawlerMain [config-file]");
            return;
        }

        CrawlerConfiguration config = new ConfigurationLoader(Path.of(args[0])).load();
        new WebCrawlerMain(config).run();
    }
}
