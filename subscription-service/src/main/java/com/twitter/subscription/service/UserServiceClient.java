package com.twitter.subscription.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.Map;

@Service
public class UserServiceClient {

    private final RestClient restClient;
    private final String userUrl;

    public UserServiceClient(
        @Value("${services.user-url}") String userUrl
    ) {
        this.restClient = RestClient.create();
        this.userUrl = userUrl;
    }

    public Map<?, ?> getUser(Long userId) {
        try {
            return restClient.get()
                .uri(userUrl + "/users/" + userId)
                .retrieve()
                .body(Map.class);
        } catch (RestClientException exception) {
            throw new IllegalStateException(
                "UserService unavailable"
            );
        }
    }
}
