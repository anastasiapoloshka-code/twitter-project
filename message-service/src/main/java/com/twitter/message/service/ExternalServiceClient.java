package com.twitter.message.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.List;
import java.util.Map;

@Service
public class ExternalServiceClient {

    private final RestClient restClient;
    private final String userUrl;
    private final String subscriptionUrl;
    private final String internalApiKey;

    public ExternalServiceClient(
        @Value("${services.user-url}") String userUrl,
        @Value("${services.subscription-url}") String subscriptionUrl,
        @Value("${services.internal-api-key}") String internalApiKey
    ) {
        this.restClient = RestClient.create();
        this.userUrl = userUrl;
        this.subscriptionUrl = subscriptionUrl;
        this.internalApiKey = internalApiKey;
    }

    public Map<?, ?> getUser(Long userId) {
        try {
            return restClient.get()
                .uri(userUrl + "/users/" + userId)
                .retrieve()
                .body(Map.class);
        } catch (RestClientException exception) {
            throw new IllegalStateException("UserService unavailable");
        }
    }

    public List<Long> getAuthorIds(Long userId) {
        try {
            Map<?, ?> response = restClient.get()
                .uri(subscriptionUrl +
                    "/internal/users/" + userId + "/subscriptions/authors")
                .header("X-Internal-API-Key", internalApiKey)
                .retrieve()
                .body(Map.class);

            return ((List<?>) response.get("author_ids"))
                .stream()
                .map(value -> ((Number) value).longValue())
                .toList();

        } catch (RestClientException exception) {
            throw new IllegalStateException(
                "SubscriptionService unavailable"
            );
        }
    }
}
