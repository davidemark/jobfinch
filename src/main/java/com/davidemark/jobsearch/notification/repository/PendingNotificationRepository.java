package com.davidemark.jobsearch.notification.repository;

import com.davidemark.jobsearch.notification.model.PendingNotification;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PendingNotificationRepository extends JpaRepository<PendingNotification, Long> {

    /**
     * Stores an entry unless one exists for this user and posting. The database resolves the
     * conflict, so a redelivered event, or two handlers at the same moment, cannot fail or
     * create a second entry (docs/adr/0012 and 0014).
     *
     * @return 1 if stored, 0 if it already existed
     */
    @Modifying
    @Query(value = """
            INSERT INTO pending_notifications (user_id, posting_id, title, url, score, explanation)
            VALUES (:userId, :postingId, :title, :url, :score, :explanation)
            ON CONFLICT (user_id, posting_id) DO NOTHING
            """, nativeQuery = true)
    int insertIfAbsent(@Param("userId") String userId, @Param("postingId") Long postingId,
            @Param("title") String title, @Param("url") String url, @Param("score") int score,
            @Param("explanation") String explanation);

    List<PendingNotification> findByUserIdAndSentAtIsNullOrderByScoreDescIdAsc(String userId);
}
