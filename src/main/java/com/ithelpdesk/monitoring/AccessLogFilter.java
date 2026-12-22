package com.ithelpdesk.monitoring;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.concurrent.TimeUnit;

/**
 * Her istek için bir log satırı yazar: metot, yol, durum kodu ve süre.
 * Sorgu parametreleri ve form alanları kişisel veri içerebileceği için loglanmaz.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class AccessLogFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(AccessLogFilter.class);

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        response.setHeader(RequestIdListener.HEADER, MDC.get(RequestIdListener.MDC_KEY));
        long start = System.nanoTime();
        boolean completed = false;
        try {
            chain.doFilter(request, response);
            completed = true;
        } finally {
            // Yakalanmamış hatada Tomcat 500'ü bu filtreden sonra ayarlar.
            int status = completed ? response.getStatus() : HttpServletResponse.SC_INTERNAL_SERVER_ERROR;
            long millis = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start);
            if (status >= 500) {
                log.error("{} {} {} {}ms", request.getMethod(), request.getRequestURI(), status, millis);
            } else {
                log.info("{} {} {} {}ms", request.getMethod(), request.getRequestURI(), status, millis);
            }
        }
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getServletPath();
        return path.startsWith("/css/") || path.startsWith("/js/") || path.startsWith("/images/");
    }
}
