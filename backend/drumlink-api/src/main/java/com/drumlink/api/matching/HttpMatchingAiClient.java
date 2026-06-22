package com.drumlink.api.matching;

import java.time.Duration;
import java.util.Optional;

import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import com.drumlink.api.matching.dto.MatchingAiRecruitMatchRequest;
import com.drumlink.api.matching.dto.MatchingAiRecruitMatchResponse;

@Component
public class HttpMatchingAiClient implements MatchingAiClient {

    private final MatchingAiProperties properties;
    private final RestClient restClient;

    public HttpMatchingAiClient(MatchingAiProperties properties) {
        this.properties = properties;
        this.restClient = RestClient.builder()
                .baseUrl(properties.getBaseUrl())
                .requestFactory(requestFactory(properties))
                .build();
    }

    @Override
    public Optional<MatchingAiRecruitMatchResponse> matchRecruitment(MatchingAiRecruitMatchRequest request) {
        if (!properties.isEnabled()) {
            return Optional.empty();
        }

        try {
            MatchingAiRecruitMatchResponse response = restClient.post()
                    .uri("/matches/recruit")
                    .body(request)
                    .retrieve()
                    .body(MatchingAiRecruitMatchResponse.class);
            return Optional.ofNullable(response);
        } catch (RestClientException exception) {
            return Optional.empty();
        }
    }

    private SimpleClientHttpRequestFactory requestFactory(MatchingAiProperties properties) {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Duration.ofMillis(properties.getConnectTimeoutMillis()));
        requestFactory.setReadTimeout(Duration.ofMillis(properties.getReadTimeoutMillis()));
        return requestFactory;
    }
}
