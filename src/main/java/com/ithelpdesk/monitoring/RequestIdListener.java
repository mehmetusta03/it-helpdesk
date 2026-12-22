package com.ithelpdesk.monitoring;

import jakarta.servlet.ServletRequestEvent;
import jakarta.servlet.ServletRequestListener;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;

import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Her isteğe bir kimlik verir ve loglarda görünmesi için MDC'ye koyar.
 *
 * Filtre yerine listener kullanılır: Tomcat, yakalanmamış hataların stack trace'ini filtreler
 * bittikten sonra loglar ve o satırda da kimliğin bulunması gerekir.
 */
@Component
public class RequestIdListener implements ServletRequestListener {

    static final String HEADER = "X-Request-Id";
    static final String MDC_KEY = "requestId";

    // Dışarıdan gelen değer loga yazıldığı için yalnızca zararsız karakterler kabul edilir.
    private static final Pattern VALID_ID = Pattern.compile("[A-Za-z0-9-]{1,64}");

    @Override
    public void requestInitialized(ServletRequestEvent event) {
        String incoming = ((HttpServletRequest) event.getServletRequest()).getHeader(HEADER);
        boolean valid = incoming != null && VALID_ID.matcher(incoming).matches();
        MDC.put(MDC_KEY, valid ? incoming : UUID.randomUUID().toString());
    }

    @Override
    public void requestDestroyed(ServletRequestEvent event) {
        MDC.remove(MDC_KEY);
    }
}
