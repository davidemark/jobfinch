package com.davidemark.jobsearch.ingestion.service;

import com.davidemark.jobsearch.ingestion.dto.FeedSource;
import java.util.List;

/** Where the list of companies to read comes from (docs/adr/0017). */
public interface FeedSources {

    /**
     * @return the sources, or an empty list if there are none
     * @throws InvalidSourcesException if the list exists but cannot be used
     */
    List<FeedSource> all();
}
