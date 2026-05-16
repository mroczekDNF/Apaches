package de.cyberparcel.apaches.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {
    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            .authorizeHttpRequests(authorize -> authorize
                .requestMatchers("/actuator", "/actuator/**").permitAll()
                .requestMatchers("/v1/a/**").hasRole("Apache")
                .requestMatchers("/v1/u/**").hasRole("Customer")
                .requestMatchers("/v1/c/**").hasRole("Courier")
                .requestMatchers("/v1/apaches/**", "/v1/apaches").hasRole("ApacheManager")
                .anyRequest().authenticated()
            )
            .oauth2ResourceServer(oauth2 -> oauth2
                .jwt(Customizer.withDefaults())
            )
            .csrf(csrf -> csrf
                .ignoringRequestMatchers("/api/**")
            );

        return http.build();
    }
}