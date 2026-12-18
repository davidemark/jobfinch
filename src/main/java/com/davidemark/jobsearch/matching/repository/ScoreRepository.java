package com.davidemark.jobsearch.matching.repository;

import com.davidemark.jobsearch.matching.model.Score;
import java.util.List;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ScoreRepository extends JpaRepository<Score, Long> {

    boolean existsByPostingIdAndUserId(Long postingId, String userId);

    /**
     * Stores a score unless the posting is already scored for this user. The conflict is
     * resolved by the database, so two handlers running at the same moment cannot fail on
     * the unique key (docs/adr/0012: an event can be delivered more than once).
     *
     * @return 1 if the score was stored, 0 if it already existed
     */
    @Modifying
    @Query(value = """
            INSERT INTO scores (posting_id, user_id, score, meets_threshold, explanation, scored_at)
            VALUES (:postingId, :userId, :score, :meetsThreshold, :explanation, now())
            ON CONFLICT (posting_id, user_id) DO NOTHING
            """, nativeQuery = true)
    int insertIfAbsent(@Param("postingId") Long postingId, @Param("userId") String userId,
            @Param("score") int score, @Param("meetsThreshold") boolean meetsThreshold,
            @Param("explanation") String explanation);

    List<Score> findByUserIdAndMeetsThresholdTrueOrderByScoreDesc(String userId);
}
