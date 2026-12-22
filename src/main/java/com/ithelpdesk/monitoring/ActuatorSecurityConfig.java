package com.ithelpdesk.monitoring;

import org.springframework.boot.actuate.autoconfigure.security.servlet.EndpointRequest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Actuator uçlarını giriş istemeden açar: Docker sağlık kontrolü ve Prometheus oturum açamaz.
 * Koruma ağ seviyesindedir, yönetim portu dışarı yayınlanmaz (bkz. application.properties).
 * Uygulama portundaki kurallar SecurityConfig'dedir ve bundan etkilenmez.
 */
@Configuration
public class ActuatorSecurityConfig {

    @Bean
    @Order(1)
    public SecurityFilterChain actuatorFilterChain(HttpSecurity http) throws Exception {
        return http
                .securityMatcher(EndpointRequest.toAnyEndpoint())
                .authorizeHttpRequests(auth -> auth.anyRequest().permitAll())
                .build();
    }
}
