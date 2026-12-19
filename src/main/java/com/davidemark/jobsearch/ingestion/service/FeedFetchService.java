package com.davidemark.jobsearch.ingestion.service;

import com.davidemark.jobsearch.ingestion.dto.FeedSource;
import com.davidemark.jobsearch.ingestion.dto.FetchResult;
import com.davidemark.jobsearch.ingestion.dto.ImportResult;
import java.io.ByteArrayInputStream;
import java.net.URI;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Downloads the feed of each source, one after the other, and gives it to the importer
 * (docs/adr/0017). A problem with one source is written in the log and never stops the others;
 * there is no retry in the same run, the next run is the retry.
 *
 * <p>This is not one transaction: the download can be slow and must not hold a database
 * connection. Each feed is imported in its own transaction by the importer.
 */
@Service
public class FeedFetchService {

    private static final Logger log = LoggerFactory.getLogger(FeedFetchService.class);

    /** Teamtailor feeds stop at this many postings (docs/adr/0004), so a feed of exactly this size may be cut. */
    private static final int FEED_LIMIT = 100;

    private final FeedSources sources;
    private final FeedDownloader downloader;
    private final PostingImportService importer;

    public FeedFetchService(FeedSources sources, FeedDownloader downloader, PostingImportService importer) {
        this.sources = sources;
        this.downloader = downloader;
        this.importer = importer;
    }

    public FetchResult fetchAll() {
        List<FeedSource> list;
        try {
            list = sources.all();
        } catch (InvalidSourcesException e) {
            log.error("The list of sources cannot be used, nothing is downloaded: {}", e.getMessage());
            return new FetchResult(0, 0);
        }
        if (list.isEmpty()) {
            log.warn("No sources are configured: nothing to download");
            return new FetchResult(0, 0);
        }
        int succeeded = 0;
        int failed = 0;
        for (FeedSource source : list) {
            try {
                fetch(source);
                succeeded++;
            } catch (RuntimeException e) {
                failed++;
                log.warn("Source {} not downloaded, the next run will try again: {}", source.name(), e.getMessage());
            }
        }
        log.info("Download finished: {} sources read, {} failed", succeeded, failed);
        return new FetchResult(succeeded, failed);
    }

    private void fetch(FeedSource source) {
        byte[] xml = downloader.download(URI.create(source.feedUrl()));
        ImportResult result = importer.importFeed(source.name(), new ByteArrayInputStream(xml));
        int total = result.imported() + result.duplicates() + result.skipped();
        if (total == 0) {
            log.warn("Source {} has no postings: is the feed still in use?", source.name());
        } else if (total == FEED_LIMIT) {
            log.warn("Source {} has exactly {} postings: the feed may be cut and some postings missing",
                    source.name(), FEED_LIMIT);
        }
        log.info("Source {}: {} new, {} already known, {} skipped", source.name(), result.imported(),
                result.duplicates(), result.skipped());
    }
}
