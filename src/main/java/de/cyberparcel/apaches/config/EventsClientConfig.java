package de.cyberparcel.apaches.config;

import java.util.Map;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.MediaType;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.web.client.RestClient;

@Configuration
@EnableConfigurationProperties(EventsProperties.class)
public class EventsClientConfig {

    private static final String CLIENT_REGISTRATION_ID = "client-service";

    @Bean
    RestClient eventsRestClient(EventsProperties properties, ClientRegistrationRepository clientRegistrationRepository) {
        ClientRegistration registration = clientRegistrationRepository.findByRegistrationId(CLIENT_REGISTRATION_ID);
        if (registration == null) {
            throw new IllegalStateException("Missing OAuth2 client registration: " + CLIENT_REGISTRATION_ID);
        }

        RestClient tokenClient = RestClient.create();

        ClientHttpRequestInterceptor authInterceptor = (request, body, execution) -> {
            String formBody = "grant_type=client_credentials&client_id=" + registration.getClientId()
                    + "&client_secret=" + registration.getClientSecret();

            Map<?, ?> tokenResponse = tokenClient.post()
                    .uri(registration.getProviderDetails().getTokenUri())
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body(formBody)
                    .retrieve()
                    .body(Map.class);

            if (tokenResponse == null || tokenResponse.get("access_token") == null) {
                throw new IllegalStateException("Could not obtain access token for " + CLIENT_REGISTRATION_ID);
            }

            request.getHeaders().setBearerAuth(tokenResponse.get("access_token").toString());
            return execution.execute(request, body);
        };

        return RestClient.builder()
                .baseUrl(properties.baseUrl())
                .requestInterceptor(authInterceptor)
                .build();
    }
}
