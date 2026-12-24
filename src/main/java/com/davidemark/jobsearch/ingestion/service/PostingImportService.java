package com.davidemark.jobsearch.ingestion.service;

import com.davidemark.jobsearch.ingestion.PostingStored;
import com.davidemark.jobsearch.ingestion.dto.FeedPosting;
import com.davidemark.jobsearch.ingestion.dto.ImportResult;
import com.davidemark.jobsearch.ingestion.dto.ParsedFeed;
import com.davidemark.jobsearch.ingestion.model.Posting;
import com.davidemark.jobsearch.ingestion.repository.PostingRepository;
import java.io.InputStream;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Reads a feed and stores the postings that are not already known. */
@Service
public class PostingImportService {

    private final TeamtailorFeedParser parser;
    private final DescriptionCleaner cleaner;
    private final PostingRepository repository;
    private final ApplicationEventPublisher events;

    public PostingImportService(TeamtailorFeedParser parser, DescriptionCleaner cleaner,
            PostingRepository repository, ApplicationEventPublisher events) {
        this.parser = parser;
        this.cleaner = cleaner;
        this.repository = repository;
        this.events = events;
    }

    /**
     * @param source name of the feed, stored with each posting; the same external id from
     *               two sources is two different postings
     */
    @Transactional
    public ImportResult importFeed(String source, InputStream xml) {
        ParsedFeed feed = parser.parse(xml);
        int imported = 0;
        int duplicates = 0;
        for (FeedPosting item : feed.postings()) {
            if (repository.existsBySourceAndExternalId(source, item.externalId())) {
                duplicates++;
                continue;
            }
            Posting posting = new Posting(source, item.externalId(), item.title(), item.url());
            posting.setDescription(item.description());
            posting.setDescriptionText(cleaner.toText(item.description()));
            posting.setPublishedAt(item.publishedAt());
            posting.setCountries(item.countries());
            posting.setRemote(item.remote());
            posting.setCompany(item.company());
            repository.save(posting);
            // Other modules (matching) react to this; ingestion does not know them (docs/adr/0012).
            events.publishEvent(new PostingStored(posting.getId(), posting.getTitle(), posting.getDescriptionText(),
                    posting.getUrl(), posting.getCountries(), posting.isRemote(), posting.getCompany()));
            imported++;
        }
        return new ImportResult(imported, duplicates, feed.skipped());
    }
}
