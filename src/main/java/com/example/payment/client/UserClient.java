package com.example.payment.client;

import com.example.payment.exceptions.ExternalServiceException;
import com.example.payment.dto.UserDTO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.util.Optional;

@Service
@Slf4j

public class UserClient {

    private final RestTemplate restTemplate;
    private final String userServiceUrl;

    public UserClient(RestTemplate restTemplate, @Value("${medisync.user.service.url}") String userServiceUrl) {
        this.restTemplate = restTemplate;
        this.userServiceUrl = userServiceUrl;
    }

    public Optional<UserDTO> getUserByUsername(String username, String token) throws Exception {
        String url = userServiceUrl + "/user/username/" + username;
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.set("Authorization", "Bearer " + token);
            HttpEntity<Void> entity = new HttpEntity<>(headers);

            ResponseEntity<UserDTO> response = restTemplate.exchange(
                    url,
                    HttpMethod.GET,
                    entity,
                    UserDTO.class
            );

            if (response.getStatusCode() == HttpStatus.OK && response.getBody() != null) {
                log.info("Successfully fetched user details for username: {}", username);
                return Optional.of(response.getBody());
            } else {
                return Optional.empty();
            }
        } catch (HttpClientErrorException.NotFound ex) {
            // User not found, which is a valid business case
            log.warn("User not found in Medisync service for username: {}", username);
            return Optional.empty();
        } catch (RestClientException ex) {
            log.error("Failed to call Medisync User Service for username: {}. Message: {}", username, ex.getMessage());
            throw new ExternalServiceException("Failed to call Medisync User Service");
        }
    }
}