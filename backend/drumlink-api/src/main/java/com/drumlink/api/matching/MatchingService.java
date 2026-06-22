package com.drumlink.api.matching;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.drumlink.api.matching.dto.MatchingAiCandidateRequest;
import com.drumlink.api.matching.dto.MatchingAiEvidenceResponse;
import com.drumlink.api.matching.dto.MatchingAiMatchResultResponse;
import com.drumlink.api.matching.dto.MatchingAiOptionsRequest;
import com.drumlink.api.matching.dto.MatchingAiRecruitMatchRequest;
import com.drumlink.api.matching.dto.MatchingAiRecruitMatchResponse;
import com.drumlink.api.matching.dto.MatchingAiRecruitPostRequest;
import com.drumlink.api.matching.dto.RecruitMatchEvidenceResponse;
import com.drumlink.api.matching.dto.RecruitMatchResponse;
import com.drumlink.api.matching.dto.RecruitMatchResultResponse;
import com.drumlink.common.exception.BusinessException;
import com.drumlink.common.exception.ErrorCode;
import com.drumlink.domain.post.Post;
import com.drumlink.domain.post.PostCategory;
import com.drumlink.domain.post.PostRepository;
import com.drumlink.domain.profile.AvailableDay;
import com.drumlink.domain.profile.DrummerProfile;
import com.drumlink.domain.profile.DrummerProfileRepository;
import com.drumlink.domain.profile.Genre;
import com.drumlink.domain.recruit.RecruitPost;
import com.drumlink.domain.recruit.RecruitPostRepository;
import com.drumlink.domain.user.UserRepository;

@Service
public class MatchingService {

    private static final int DEFAULT_MATCH_LIMIT = 5;
    private static final int REGION_MATCH_SCORE = 30;
    private static final int GENRE_MATCH_SCORE = 30;
    private static final int AVAILABLE_DAY_MATCH_SCORE = 20;
    private static final int CAREER_MATCH_SCORE = 20;
    private static final String BACKEND_FALLBACK_WARNING =
            "matching-ai-service 호출 실패로 backend fallback matching을 사용했습니다.";

    private final PostRepository postRepository;
    private final RecruitPostRepository recruitPostRepository;
    private final DrummerProfileRepository drummerProfileRepository;
    private final UserRepository userRepository;
    private final MatchingAiClient matchingAiClient;

    public MatchingService(
            PostRepository postRepository,
            RecruitPostRepository recruitPostRepository,
            DrummerProfileRepository drummerProfileRepository,
            UserRepository userRepository,
            MatchingAiClient matchingAiClient
    ) {
        this.postRepository = postRepository;
        this.recruitPostRepository = recruitPostRepository;
        this.drummerProfileRepository = drummerProfileRepository;
        this.userRepository = userRepository;
        this.matchingAiClient = matchingAiClient;
    }

    @Transactional(readOnly = true)
    public RecruitMatchResponse matchRecruitment(Long recruitPostId) {
        Post post = postRepository.findById(recruitPostId)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "Recruit post not found"));
        if (post.getCategory() != PostCategory.RECRUIT) {
            throw new BusinessException(ErrorCode.INVALID_INPUT_VALUE, "Post is not a recruit post");
        }

        RecruitPost recruitPost = recruitPostRepository.findByPostId(recruitPostId)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "Recruit post detail not found"));
        List<DrummerProfile> candidates = drummerProfileRepository.findPublicProfiles();

        MatchingAiRecruitMatchRequest aiRequest = buildAiRequest(post, recruitPost, candidates);
        return matchingAiClient.matchRecruitment(aiRequest)
                .map(this::toResponse)
                .orElseGet(() -> buildBackendFallbackResponse(aiRequest.requestId(), recruitPost, candidates));
    }

    private MatchingAiRecruitMatchRequest buildAiRequest(
            Post post,
            RecruitPost recruitPost,
            List<DrummerProfile> candidates
    ) {
        return new MatchingAiRecruitMatchRequest(
                "recruit-" + post.getId(),
                new MatchingAiRecruitPostRequest(
                        post.getId(),
                        post.getTitle(),
                        post.getContent(),
                        recruitPost.getBandName(),
                        recruitPost.getGenre().name(),
                        recruitPost.getRegion(),
                        recruitPost.getRequiredCareerYears(),
                        recruitPost.getPracticeDay().name(),
                        recruitPost.getRecruitmentStatus().name()
                ),
                candidates.stream()
                        .map(this::toAiCandidateRequest)
                        .toList(),
                new MatchingAiOptionsRequest(DEFAULT_MATCH_LIMIT, true, true)
        );
    }

    private MatchingAiCandidateRequest toAiCandidateRequest(DrummerProfile profile) {
        String nickname = userRepository.findById(profile.getUserId())
                .map(user -> user.getNickname())
                .orElse("user-" + profile.getUserId());

        return new MatchingAiCandidateRequest(
                profile.getId(),
                profile.getUserId(),
                nickname,
                profile.getRegion(),
                profile.getCareerYears(),
                profile.getGenres().stream().map(Genre::name).toList(),
                profile.getAvailableDays().stream().map(AvailableDay::name).toList(),
                profile.getIntroduction(),
                List.of()
        );
    }

    private RecruitMatchResponse toResponse(MatchingAiRecruitMatchResponse aiResponse) {
        return new RecruitMatchResponse(
                aiResponse.requestId(),
                aiResponse.results().stream()
                        .map(this::toResultResponse)
                        .toList(),
                aiResponse.fallbackUsed(),
                aiResponse.warnings()
        );
    }

    private RecruitMatchResultResponse toResultResponse(MatchingAiMatchResultResponse result) {
        return new RecruitMatchResultResponse(
                result.profileId(),
                result.userId(),
                result.nickname(),
                result.finalScore(),
                result.ruleScore(),
                result.aiScore(),
                result.confidence(),
                result.summary(),
                result.reasons(),
                result.risks(),
                result.missingInformation(),
                result.retrievedEvidence().stream()
                        .map(this::toEvidenceResponse)
                        .toList(),
                result.fallbackUsed()
        );
    }

    private RecruitMatchEvidenceResponse toEvidenceResponse(MatchingAiEvidenceResponse evidence) {
        return new RecruitMatchEvidenceResponse(
                evidence.sourceType(),
                evidence.sourceId(),
                evidence.text()
        );
    }

    private RecruitMatchResponse buildBackendFallbackResponse(
            String requestId,
            RecruitPost recruitPost,
            List<DrummerProfile> candidates
    ) {
        List<RecruitMatchResultResponse> results = candidates.stream()
                .map(candidate -> buildFallbackResult(recruitPost, candidate))
                .sorted(Comparator
                        .comparingInt(RecruitMatchResultResponse::finalScore)
                        .reversed()
                        .thenComparing(Comparator.comparingInt(RecruitMatchResultResponse::ruleScore).reversed())
                        .thenComparing(RecruitMatchResultResponse::profileId))
                .limit(DEFAULT_MATCH_LIMIT)
                .toList();

        return new RecruitMatchResponse(
                requestId,
                results,
                true,
                List.of(BACKEND_FALLBACK_WARNING)
        );
    }

    private RecruitMatchResultResponse buildFallbackResult(RecruitPost recruitPost, DrummerProfile candidate) {
        int score = 0;
        List<String> reasons = new ArrayList<>();
        List<String> risks = new ArrayList<>();
        List<String> missingInformation = new ArrayList<>();

        if (recruitPost.getRegion().equals(candidate.getRegion())) {
            score += REGION_MATCH_SCORE;
            reasons.add("지역이 " + candidate.getRegion() + "로 모집 지역과 일치합니다.");
        } else {
            risks.add("모집 지역은 " + recruitPost.getRegion() + "이고 후보 지역은 " + candidate.getRegion() + "입니다.");
        }

        if (candidate.getGenres().contains(recruitPost.getGenre())) {
            score += GENRE_MATCH_SCORE;
            reasons.add(recruitPost.getGenre().name() + " 장르 조건이 후보 프로필 장르와 일치합니다.");
        } else {
            risks.add(recruitPost.getGenre().name() + " 장르가 후보 프로필 장르에 명확히 포함되어 있지 않습니다.");
        }

        if (candidate.getAvailableDays().contains(recruitPost.getPracticeDay())) {
            score += AVAILABLE_DAY_MATCH_SCORE;
            reasons.add(recruitPost.getPracticeDay().name() + " 합주 가능 요일이 일치합니다.");
        } else {
            risks.add(recruitPost.getPracticeDay().name() + " 합주 가능 여부가 후보 프로필과 일치하지 않습니다.");
        }

        if (candidate.getCareerYears() >= recruitPost.getRequiredCareerYears()) {
            score += CAREER_MATCH_SCORE;
            reasons.add("후보 경력 " + candidate.getCareerYears() + "년이 필요 경력 "
                    + recruitPost.getRequiredCareerYears() + "년을 충족합니다.");
        } else {
            risks.add("후보 경력 " + candidate.getCareerYears() + "년이 필요 경력 "
                    + recruitPost.getRequiredCareerYears() + "년보다 낮습니다.");
        }

        if (candidate.getIntroduction() == null || candidate.getIntroduction().isBlank()) {
            missingInformation.add("후보 프로필 자기소개가 비어 있어 성향 판단이 제한됩니다.");
        }

        if (reasons.isEmpty()) {
            reasons.add("정형 조건에서 뚜렷한 일치 항목을 찾지 못했습니다.");
        }

        Long userId = candidate.getUserId();
        String nickname = userRepository.findById(userId)
                .map(user -> user.getNickname())
                .orElse("user-" + userId);

        return new RecruitMatchResultResponse(
                candidate.getId(),
                userId,
                nickname,
                score,
                score,
                null,
                confidenceFor(score, missingInformation),
                summaryFor(score, nickname),
                reasons,
                risks,
                missingInformation,
                List.of(),
                true
        );
    }

    private String confidenceFor(int score, List<String> missingInformation) {
        if (score >= 80 && missingInformation.isEmpty()) {
            return "HIGH";
        }
        if (score >= 50) {
            return "MEDIUM";
        }
        return "LOW";
    }

    private String summaryFor(int score, String nickname) {
        if (score >= 80) {
            return nickname + "님은 모집 조건과 전반적으로 잘 맞는 후보입니다.";
        }
        if (score >= 50) {
            return nickname + "님은 일부 조건이 맞지만 추가 확인이 필요한 후보입니다.";
        }
        return nickname + "님은 현재 정형 조건 기준으로는 적합도가 낮은 후보입니다.";
    }
}
