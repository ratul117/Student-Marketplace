package com.marketplace.marketplace_web.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.registration.InMemoryClientRegistrationRepository;
import org.springframework.security.config.oauth2.client.CommonOAuth2Provider;

@Configuration
@ConditionalOnProperty(name = "google.oauth.enabled", havingValue = "true")
public class GoogleOAuthClientConfig {
    @Bean
    ClientRegistrationRepository clientRegistrationRepository(
            org.springframework.core.env.Environment environment) {
        String clientId = environment.getProperty("google.oauth.client-id", "").trim();
        String clientSecret = environment.getProperty("google.oauth.client-secret", "").trim();
        if (clientId.isEmpty() || clientSecret.isEmpty()) {
            throw new IllegalStateException("Google sign-in is enabled, but GOOGLE_CLIENT_ID or GOOGLE_CLIENT_SECRET is missing.");
        }
        ClientRegistration google = CommonOAuth2Provider.GOOGLE.getBuilder("google")
                .clientId(clientId)
                .clientSecret(clientSecret)
                .scope("openid", "profile", "email")
                .redirectUri("{baseUrl}/login/oauth2/code/{registrationId}")
                .build();
        return new InMemoryClientRegistrationRepository(google);
    }
}
