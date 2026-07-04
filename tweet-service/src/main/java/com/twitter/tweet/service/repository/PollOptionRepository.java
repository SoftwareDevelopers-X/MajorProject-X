package com.twitter.tweet.service.repository;

import com.twitter.tweet.service.model.PollOption;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PollOptionRepository extends JpaRepository<PollOption, Long> {
    Optional<PollOption> findByIdAndPoll_Id(Long id, Long pollId);

    List<PollOption> findByPoll_Id(Long pollId);
}
