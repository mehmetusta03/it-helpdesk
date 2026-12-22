package com.ithelpdesk.monitoring;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;
import org.springframework.security.authentication.event.AbstractAuthenticationFailureEvent;
import org.springframework.security.authentication.event.AuthenticationSuccessEvent;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.WebAuthenticationDetails;
import org.springframework.stereotype.Component;

/** Giriş denemelerini loglar. */
@Component
public class AuthenticationEventLogger {

    private static final Logger log = LoggerFactory.getLogger(AuthenticationEventLogger.class);

    @EventListener
    public void onSuccess(AuthenticationSuccessEvent event) {
        log.info("login succeeded user={} ip={}", event.getAuthentication().getName(),
                remoteAddress(event.getAuthentication()));
    }

    // Kullanıcı adı bilerek yazılmaz: şifresini yanlışlıkla bu alana yazanlar olabilir.
    @EventListener
    public void onFailure(AbstractAuthenticationFailureEvent event) {
        log.warn("login failed reason={} ip={}", event.getException().getClass().getSimpleName(),
                remoteAddress(event.getAuthentication()));
    }

    private static String remoteAddress(Authentication authentication) {
        return authentication.getDetails() instanceof WebAuthenticationDetails details
                ? details.getRemoteAddress() : "unknown";
    }
}
