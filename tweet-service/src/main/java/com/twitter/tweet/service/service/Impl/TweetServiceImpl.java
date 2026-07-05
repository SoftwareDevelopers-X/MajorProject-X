package com.twitter.tweet.service.service.Impl;

import com.twitter.events.TweetCreatedEvent;
import com.twitter.events.TweetDeletedEvent;
import com.twitter.events.TweetUpdatedEvent;
import com.twitter.tweet.service.client.AuthServiceClient;
import com.twitter.tweet.service.dto.request.MediaRequest;
import com.twitter.tweet.service.dto.request.TweetRequest;
import com.twitter.tweet.service.dto.request.UpdateTweetRequest;
import com.twitter.tweet.service.dto.response.HashtagResponse;
import com.twitter.tweet.service.dto.response.TweetResponse;
import com.twitter.tweet.service.dto.response.UserResponse;
import com.twitter.tweet.service.enums.TweetStatus;
import com.twitter.tweet.service.events.producer.TweetProducer;
import com.twitter.tweet.service.exceptions.customExceptions.TweetNotFoundException;
import com.twitter.tweet.service.exceptions.customExceptions.UnauthorizedTweetAccessException;
import com.twitter.tweet.service.mapper.TweetResponseMapper;
import com.twitter.tweet.service.model.Hashtag;
import com.twitter.tweet.service.model.Tweet;
import com.twitter.tweet.service.model.TweetHashtag;
import com.twitter.tweet.service.model.TweetMedia;
import com.twitter.tweet.service.repository.HashtagRepository;
import com.twitter.tweet.service.repository.TweetHashtagRepository;
import com.twitter.tweet.service.repository.TweetMediaRepository;
import com.twitter.tweet.service.repository.TweetRepository;
import com.twitter.tweet.service.repository.elastic.TweetSearchRepository;
import com.twitter.tweet.service.search.TweetDocument;
import com.twitter.tweet.service.service.TrendingService;
import com.twitter.tweet.service.service.TweetService;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class TweetServiceImpl implements TweetService {

    private final TweetRepository tweetRepository;
    private final TweetMediaRepository tweetMediaRepository;
    private final HashtagRepository hashtagRepository;
    private final TweetHashtagRepository tweetHashtagRepository;
    private final TrendingService trendingService;
    private final TweetProducer tweetProducer;
    private final TweetSearchRepository tweetSearchRepository;
    private final AuthServiceClient authServiceClient;


    @Override
    @Transactional
    public TweetResponse createTweet(TweetRequest request, Long userId) {

        log.info("Creating tweet for user {}", userId);
        Tweet tweet = Tweet.builder()
                .userId(userId)
                .content(request.getContent())
                .status(TweetStatus.PUBLISHED)
                .build();

        Tweet savedTweet = tweetRepository.save(tweet);

        attachHashtags(savedTweet, request.getHashtags());
        attachMedia(savedTweet, request.getMediaUrls());

        UserResponse user = authServiceClient.getUserById(userId);

        String username = user.getUsername();
        List<String> eventMediaUrls = List.of();
        if (request.getMediaUrls() != null) {
            eventMediaUrls = request.getMediaUrls().stream()
                    .map(MediaRequest::getMediaUrl)
                    .toList();
        }

        List<String> eventHashtags = savedTweet.getTweetHashtags()
                .stream()
                .map(th -> th.getHashtag().getName())
                .toList();

        TweetCreatedEvent event = this.getTweetCreatedEvent(savedTweet, eventHashtags,username,eventMediaUrls);
        tweetProducer.publishTweetCreatedEvent(event);
        return TweetResponseMapper.mapToResponse(savedTweet);
    }

    private TweetCreatedEvent getTweetCreatedEvent(Tweet savedTweet, List<String> hashtags, String username,List<String> eventMediaUrls){
        TweetCreatedEvent event = TweetCreatedEvent.builder()
                .tweetId(savedTweet.getTweetId())
                .userId(savedTweet.getUserId())
                .content(savedTweet.getContent())
                .hashtags(hashtags)
                .likeCount(savedTweet.getLikeCount())
                .replyCount(savedTweet.getReplyCount())
                .retweetCount(savedTweet.getRetweetCount())
                .viewCount(savedTweet.getViewCount())
                .username(username)
                .createdAt(savedTweet.getCreatedAt())
                .mediaUrls(eventMediaUrls)
                .build();
        return event;
    }

    @Override
    @Transactional
    public TweetResponse saveDraft(TweetRequest request, Long userId) {
        log.info("Saving draft for user {}", userId);
        Tweet draft = Tweet.builder()
                .userId(userId)
                .content(request.getContent())
                .status(TweetStatus.DRAFT)
                .build();

        Tweet savedDraft = tweetRepository.save(draft);
        attachHashtags(savedDraft, request.getHashtags());
        attachMedia(savedDraft, request.getMediaUrls());
        return TweetResponseMapper.mapToResponse(savedDraft);
    }

    @Override
    public List<TweetResponse> getDraftsByUser(Long userId) {
        log.info("Fetching drafts for user {}", userId);
        return tweetRepository.findByUserIdAndStatusOrderByUpdatedAtDesc(userId, TweetStatus.DRAFT)
                .stream()
                .map(TweetResponseMapper::mapToResponse)
                .toList();
    }

    @Override
    public TweetResponse getDraft(Long draftId, Long userId) {
        return TweetResponseMapper.mapToResponse(getOwnedDraftOrThrow(draftId, userId));
    }

    @Override
    @Transactional
    public TweetResponse updateDraft(Long draftId, TweetRequest request, Long userId) {
        log.info("Updating draft {} by user {}", draftId, userId);
        Tweet draft = getOwnedDraftOrThrow(draftId, userId);
        draft.setContent(request.getContent());
        draft.getTweetHashtags().clear();
        draft.getMediaList().clear();
        Tweet savedDraft = tweetRepository.save(draft);
        attachHashtags(savedDraft, request.getHashtags());
        attachMedia(savedDraft, request.getMediaUrls());
        return TweetResponseMapper.mapToResponse(savedDraft);
    }

    @Override
    @Transactional
    public void deleteDraft(Long draftId, Long userId) {
        log.info("Deleting draft {} by user {}", draftId, userId);
        Tweet draft = getOwnedDraftOrThrow(draftId, userId);
        tweetRepository.delete(draft);
    }

    @Override
    @Transactional
    public TweetResponse publishDraft(Long draftId, Long userId) {
        log.info("Publishing draft {} by user {}", draftId, userId);
        Tweet draft = getOwnedDraftOrThrow(draftId, userId);
        draft.setStatus(TweetStatus.PUBLISHED);
        draft.setCreatedAt(LocalDateTime.now());
        Tweet publishedTweet = tweetRepository.save(draft);

        UserResponse user = authServiceClient.getUserById(userId);
        String username = user.getUsername();
        List<String> mediaUrls = publishedTweet.getMediaList()
                .stream()
                .map(TweetMedia::getMediaUrl)
                .toList();
        List<String> hashtags = publishedTweet.getTweetHashtags()
                .stream()
                .map(th -> th.getHashtag().getName())
                .toList();

        TweetCreatedEvent event = this.getTweetCreatedEvent(publishedTweet, hashtags, username, mediaUrls);
        tweetProducer.publishTweetCreatedEvent(event);
        return TweetResponseMapper.mapToResponse(publishedTweet);
    }

    private void attachHashtags(Tweet tweet, List<String> hashtags) {
        if (hashtags == null || hashtags.isEmpty()) {
            return;
        }

        for (String hashtagName : hashtags) {
            String normalizedName = hashtagName.toLowerCase().trim();
            if (normalizedName.isBlank()) {
                continue;
            }

            Hashtag hashtag;
            try {
                hashtag = hashtagRepository.findByName(normalizedName)
                        .orElseGet(() ->
                                hashtagRepository.save(
                                        Hashtag.builder()
                                                .name(normalizedName)
                                                .build()
                                )
                        );
            } catch (DataIntegrityViolationException ex) {
                log.error("Exception occurred while attaching hashtag {}", ex.getMessage());
                hashtag = hashtagRepository.findByName(normalizedName).orElseThrow();
            }

            TweetHashtag tweetHashtag = TweetHashtag.builder()
                    .tweet(tweet)
                    .hashtag(hashtag)
                    .build();

            tweetHashtagRepository.save(tweetHashtag);
            tweet.getTweetHashtags().add(tweetHashtag);
        }
    }

    private void attachMedia(Tweet tweet, List<MediaRequest> mediaRequests) {
        if (mediaRequests == null) {
            return;
        }

        for (MediaRequest mediaRequest : mediaRequests) {
            TweetMedia media = TweetMedia.builder()
                    .mediaUrl(mediaRequest.getMediaUrl())
                    .mediaType(mediaRequest.getMediaType())
                    .tweet(tweet)
                    .build();

            tweetMediaRepository.save(media);
            tweet.getMediaList().add(media);
        }
    }


    @Override
    public TweetResponse getTweet(Long tweetId) {
        Tweet tweet = this.getTweetOrThrow(tweetId);
        if (tweet.getStatus() != TweetStatus.PUBLISHED) {
            throw new TweetNotFoundException("Tweet not found");
        }
        return TweetResponseMapper.mapToResponse(tweet);
    }


    @Override
    @Transactional
    public TweetResponse updateTweet(Long tweetId, UpdateTweetRequest request, Long userId) {
        log.info("Updating tweet {} by user {}", tweetId, userId);
        Tweet tweet = getTweetOrThrow(tweetId);
        if (tweet.getStatus() != TweetStatus.PUBLISHED) {
            throw new TweetNotFoundException("Tweet not found");
        }
        if (!tweet.getUserId().equals(userId)) {
            throw new UnauthorizedTweetAccessException("You are not allowed to update this tweet");
        }
        tweet.setContent(request.getContent());
        Tweet updatedTweet = tweetRepository.save(tweet);

        TweetUpdatedEvent event = TweetUpdatedEvent.builder()
                .tweetId(updatedTweet.getTweetId())
                .content(updatedTweet.getContent())
                .hashtags(updatedTweet.getTweetHashtags()
                        .stream()
                        .map(th -> th.getHashtag().getName())
                        .toList()
                )
                .build();

        tweetProducer.publishTweetUpdatedEvent(event);
        return TweetResponseMapper.mapToResponse(updatedTweet);
    }


    @Override
    @Transactional
    public void deleteTweet(Long tweetId, Long userId, String role) {
        log.info("Deleting tweet {} by user {}", tweetId, userId);
        Tweet tweet = this.getTweetOrThrow(tweetId);
        if (tweet.getStatus() != TweetStatus.PUBLISHED) {
            throw new TweetNotFoundException("Tweet not found");
        }
        if (!tweet.getUserId().equals(userId) && !"ADMIN".equalsIgnoreCase(role)) {
            throw new UnauthorizedTweetAccessException("You are not allowed to delete this tweet");
        }
        tweetRepository.delete(tweet);
        TweetDeletedEvent event = TweetDeletedEvent.builder()
                .tweetId(tweetId)
                .build();
        tweetProducer.publishTweetDeletedEvent(event);
        log.info("Tweet {} deleted successfully", tweetId);
    }


    @Override
    public List<TweetResponse> getUserTweets(Long userId) {
        log.info("Fetching tweets of user {}", userId);
        return tweetRepository.findByUserIdAndStatusOrderByCreatedAtDesc(userId, TweetStatus.PUBLISHED)
                .stream()
                .map(TweetResponseMapper::mapToResponse)
                .toList();
    }

    @Override
    public List<TweetResponse> getTweetsByHashtag(String hashtagName) {
        log.info("Fetching tweets for hashtag {}", hashtagName);
        hashtagName = hashtagName.toLowerCase().trim();
        List<TweetHashtag> tweetHashtags = tweetHashtagRepository.findByHashtag_NameAndTweet_Status(hashtagName, TweetStatus.PUBLISHED);
        return tweetHashtags.stream()
                .map(TweetHashtag::getTweet)
                .map(TweetResponseMapper::mapToResponse)
                .toList();
    }

    private Tweet getTweetOrThrow(Long tweetId) {
        Optional<Tweet> optionalTweet = this.tweetRepository.findById(tweetId);
        if (optionalTweet.isEmpty()) {
            log.error("Tweet not found with id {}", tweetId);
            throw new TweetNotFoundException("Tweet not found");
        }
        return optionalTweet.get();
    }

    private Tweet getOwnedDraftOrThrow(Long draftId, Long userId) {
        Tweet draft = getTweetOrThrow(draftId);
        if (draft.getStatus() != TweetStatus.DRAFT) {
            throw new TweetNotFoundException("Draft not found");
        }
        if (!draft.getUserId().equals(userId)) {
            throw new UnauthorizedTweetAccessException("You are not allowed to access this draft");
        }
        return draft;
    }

    @Override
    public Page<TweetResponse> getAllTweets(int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        return tweetRepository.findByStatus(TweetStatus.PUBLISHED, pageable).map(TweetResponseMapper::mapToResponse);
    }


    @Override
    public List<TweetResponse> getTrendingTweets(String window) {
        List<Tweet> trendingTweets = trendingService.getTrendingTweets(window);
        return trendingTweets.stream()
                .map(TweetResponseMapper::mapToResponse)
                .toList();
    }

    @Override
    public List<TweetResponse> searchTweets(String keyword) {
        log.info("Searching tweets with keyword {}", keyword);
        if (keyword == null || keyword.trim().isEmpty()) {
            return List.of();
        }
        String wildcardPattern = "*" + keyword.trim() + "*";
        return tweetSearchRepository
                .searchAll(wildcardPattern)
                .stream()
                .map(this::mapDocumentToResponse)
                .toList();
    }

    @Override
    public List<TweetResponse> searchSuggestions(String keyword) {
        log.info("Fetching suggestions for {}", keyword);
        if (keyword == null || keyword.trim().isEmpty()) {
            return List.of();
        }
        String wildcardPattern = "*" + keyword.trim() + "*";
        return tweetSearchRepository
                .searchSuggestions(wildcardPattern)
                .stream()
                .map(this::mapDocumentToResponse)
                .toList();
    }


    private TweetResponse mapDocumentToResponse(TweetDocument document) {
        return TweetResponse.builder()
                .tweetId(document.getTweetId())
                .userId(document.getUserId())
                .content(document.getContent())
                .hashtags(document.getHashtags())
                .mediaUrls(document.getMediaUrls())
                .likeCount(document.getLikeCount())
                .replyCount(document.getReplyCount())
                .retweetCount(document.getRetweetCount())
                .viewCount(document.getViewCount())
                .createdAt(document.getCreatedAt())
                .status(TweetStatus.PUBLISHED)
                .build();
    }

    @Override
    public List<TweetResponse> getTweetsByUserIds(List<Long> userIds) {
        log.info("Fetching tweets for user IDs {}", userIds);
        return tweetRepository.findByUserIdInAndStatusOrderByCreatedAtDesc(userIds, TweetStatus.PUBLISHED)
                .stream()
                .map(TweetResponseMapper::mapToResponse)
                .toList();
    }

    @Override
    public List<HashtagResponse> getTrendingHashtags() {
        List<Object[]> results = hashtagRepository.findTrendingHashtags(PageRequest.of(0, 20));
        List<HashtagResponse> responses = new ArrayList<>();
        for (Object[] row : results) {
            responses.add(HashtagResponse.builder()
                    .hashtag((String) row[0])
                    .posts((Long) row[1])
                    .build());
        }
        return responses;
    }
}
