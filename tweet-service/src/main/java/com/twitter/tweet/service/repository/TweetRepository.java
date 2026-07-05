package com.twitter.tweet.service.repository;

import com.twitter.tweet.service.model.Tweet;
import com.twitter.tweet.service.enums.TweetStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface TweetRepository extends JpaRepository<Tweet,Long> {
    List<Tweet> findByUserIdAndStatusOrderByCreatedAtDesc(Long userId, TweetStatus status);

    List<Tweet> findByUserIdAndStatusOrderByUpdatedAtDesc(Long userId, TweetStatus status);

    List<Tweet> findByUserIdInAndStatusOrderByCreatedAtDesc(List<Long> userIds, TweetStatus status);

    Page<Tweet> findByStatus(TweetStatus status, Pageable pageable);

    List<Tweet> findByStatus(TweetStatus status);

    @Query("""
            SELECT t
               FROM Tweet t
               WHERE t.createdAt >= :fromTime
               AND t.status = :status
         """)
    List<Tweet> findByCreatedAtAfterAndStatus(LocalDateTime fromTime, TweetStatus status);
}
