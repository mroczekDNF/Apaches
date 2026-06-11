package de.cyberparcel.apaches.security;

import java.util.Collection;
import java.util.Collections;
import java.util.Map;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.convert.converter.Converter;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;

@Configuration

public class SecurityConfig {
    static final String APACHE_MANAGER = "apache manager";
    static final String BRANCH_EMPLOYEE = "branch employee";
    static final String CUSTOMER = "customer";
    static final String COURIER = "courier";
    static final String LOGISTICS_MANAGER = "logistics manager";

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers("/scalar.html", "/swagger-ui.html", "/swagger-ui/**", "/openapi.yaml")
                        .permitAll()
                        .requestMatchers("/actuator", "/actuator/**").permitAll()
                        .requestMatchers("/v1/stats", "/v1/stats/requests").hasAnyAuthority(APACHE_MANAGER)
                        .requestMatchers("/v1/apaches/reports")
                        .hasAnyAuthority(LOGISTICS_MANAGER, APACHE_MANAGER)
                        .requestMatchers(HttpMethod.GET, "/v1/apaches").permitAll()
                        .requestMatchers("/v1/apaches/**")
                        .hasAuthority(APACHE_MANAGER)
                        .requestMatchers("/v1/a/**")
                        .hasAuthority(BRANCH_EMPLOYEE)
                        .requestMatchers("/v1/u/**")
                        .hasAuthority(CUSTOMER)
                        .requestMatchers("/v1/c/**")
                        .hasAuthority(COURIER)
                        .anyRequest().authenticated())

                .oauth2ResourceServer(oauth2 -> oauth2
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter())))

                .csrf(csrf -> csrf
                        .ignoringRequestMatchers("/api/**"));

        return http.build();
    }

    @Bean
    JwtAuthenticationConverter jwtAuthenticationConverter() {
        Converter<Jwt, Collection<GrantedAuthority>> realmRolesConverter = jwt -> {
            Map<String, Object> realmAccess = jwt.getClaimAsMap("realm_access");

            if (realmAccess == null) {
                return Collections.emptyList();
            }

            Object roles = realmAccess.get("roles");

            if (!(roles instanceof Collection<?> roleNames)) {
                return Collections.emptyList();
            }

            return roleNames.stream()
                    .filter(String.class::isInstance)
                    .map(String.class::cast)
                    .map(SimpleGrantedAuthority::new)
                    .map(GrantedAuthority.class::cast)
                    .toList();
        };

        JwtAuthenticationConverter jwtAuthenticationConverter = new JwtAuthenticationConverter();
        jwtAuthenticationConverter.setJwtGrantedAuthoritiesConverter(realmRolesConverter);
        return jwtAuthenticationConverter;
    }
}
