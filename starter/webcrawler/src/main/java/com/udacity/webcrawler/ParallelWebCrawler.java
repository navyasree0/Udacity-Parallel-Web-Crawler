package com.udacity.webcrawler;

import com.udacity.webcrawler.json.CrawlResult;
import com.udacity.webcrawler.parser.PageParser;
import com.udacity.webcrawler.parser.PageParserFactory;
import javax.inject.Inject;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.ForkJoinPool;
import java.util.concurrent.RecursiveAction;
import java.util.regex.Pattern;

final class ParallelWebCrawler implements WebCrawler {

    private final Clock clock;
    private final PageParserFactory parserFactory;
    private final Duration timeout;
    private final int popularWordCount;
    private final int maxDepth;
    private final List<Pattern> ignoredUrls;
    private final ForkJoinPool pool;

    private final ConcurrentMap<String, Integer> counts = new ConcurrentHashMap<>();
    private final ConcurrentMap<String, Boolean> visitedUrls = new ConcurrentHashMap<>();

    @Inject
    ParallelWebCrawler(
            Clock clock,
            PageParserFactory parserFactory,
            @Timeout Duration timeout,
            @PopularWordCount int popularWordCount,
            @MaxDepth int maxDepth,
            @IgnoredUrls List<Pattern> ignoredUrls,
            @TargetParallelism int threadCount) {

        this.clock = clock;
        this.parserFactory = parserFactory;
        this.timeout = timeout;
        this.popularWordCount = popularWordCount;
        this.maxDepth = maxDepth;
        this.ignoredUrls = ignoredUrls;
        this.pool = new ForkJoinPool(Math.min(threadCount, getMaxParallelism()));
    }

    @Override
    public CrawlResult crawl(List<String> startingUrls) {
        Instant deadline = clock.instant().plus(timeout);

        for (String url : startingUrls) {
            pool.invoke(new CrawlTask(url, deadline, maxDepth));
        }

        int urlsVisited = visitedUrls.size();

        if (counts.isEmpty() || popularWordCount <= 0) {
            return new CrawlResult.Builder()
                    .setWordCounts(Map.of())
                    .setUrlsVisited(urlsVisited)
                    .build();
        }

        Map<String, Integer> sortedCounts =
                WordCounts.sort(counts, popularWordCount);

        return new CrawlResult.Builder()
                .setWordCounts(sortedCounts)
                .setUrlsVisited(urlsVisited)
                .build();
    }


    @Override
    public int getMaxParallelism() {
        return Runtime.getRuntime().availableProcessors();
    }

    private final class CrawlTask extends RecursiveAction {
        private final String url;
        private final Instant deadline;
        private final int depth;

        CrawlTask(String url, Instant deadline, int depth) {
            this.url = url;
            this.deadline = deadline;
            this.depth = depth;
        }

        @Override
        protected void compute() {
            if (depth == 0 || clock.instant().isAfter(deadline)) {
                return;
            }

            for (Pattern pattern : ignoredUrls) {
                if (pattern.matcher(url).matches()) {
                    return;
                }
            }

            if (visitedUrls.putIfAbsent(url, Boolean.TRUE) != null) {
                return;
            }

            PageParser.Result result = parserFactory.get(url).parse();

            for (Map.Entry<String, Integer> e : result.getWordCounts().entrySet()) {
                counts.merge(e.getKey(), e.getValue(), Integer::sum);
            }

            List<CrawlTask> subtasks = new ArrayList<>();
            for (String l : result.getLinks()) {
                subtasks.add(new CrawlTask(l, deadline, depth - 1));
            }
            invokeAll(subtasks);
        }
    }
}
