package com.davidemark.jobsearch.ingestion.repository;

import com.davidemark.jobsearch.ingestion.model.Posting;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PostingRepository extends JpaRepository<Posting, Long> {

    Optional<Posting> findBySourceAndExternalId(String source, String externalId);

    boolean existsBySourceAndExternalId(String source, String externalId);
}
