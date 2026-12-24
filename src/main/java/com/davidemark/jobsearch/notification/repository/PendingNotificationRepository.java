package com.davidemark.jobsearch.notification.repository;

import com.davidemark.jobsearch.notification.model.PendingNotification;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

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
            INSERT INTO pending_notifications (user_id, posting_id, title, url, score, explanation, company)
            VALUES (:userId, :postingId, :title, :url, :score, :explanation, CAST(:company AS TEXT))
            ON CONFLICT (user_id, posting_id) DO NOTHING
            """, nativeQuery = true)
    int insertIfAbsent(@Param("userId") String userId, @Param("postingId") Long postingId,
            @Param("title") String title, @Param("url") String url, @Param("score") int score,
            @Param("explanation") String explanation, @Param("company") String company);

    /** An entry without a company name. */
    default int insertIfAbsent(String userId, Long postingId, String title, String url, int score,
            String explanation) {
        return insertIfAbsent(userId, postingId, title, url, score, explanation, null);
    }

    List<PendingNotification> findByUserIdAndSentAtIsNullOrderByScoreDescIdAsc(String userId);

    /** The users who have at least one entry not yet sent. */
    @Query("select distinct p.userId from PendingNotification p where p.sentAt is null order by p.userId")
    List<String> findUserIdsWithUnsent();

    /** Marks entries as sent; one already marked keeps its first time. Returns how many changed. */
    @Transactional
    @Modifying(clearAutomatically = true)
    @Query("update PendingNotification p set p.sentAt = :at where p.id in :ids and p.sentAt is null")
    int markSent(@Param("ids") Collection<Long> ids, @Param("at") Instant at);
}
