package com.ithelpdesk.config;

import jakarta.servlet.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.io.IOException;

/**
 * XSS protection filter that sanitizes request parameters
 * by stripping dangerous HTML/script tags.
 */
@Component
@Order(1)
public class XssFilter implements Filter {

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        chain.doFilter(new XssRequestWrapper((HttpServletRequest) request), response);
    }

    private static class XssRequestWrapper extends HttpServletRequestWrapper {

        XssRequestWrapper(HttpServletRequest request) {
            super(request);
        }

        @Override
        public String getParameter(String name) {
            String value = super.getParameter(name);
            return sanitize(value);
        }

        @Override
        public String[] getParameterValues(String name) {
            String[] values = super.getParameterValues(name);
            if (values == null) return null;
            String[] sanitized = new String[values.length];
            for (int i = 0; i < values.length; i++) {
                sanitized[i] = sanitize(values[i]);
            }
            return sanitized;
        }

        private String sanitize(String value) {
            if (value == null) return null;
            // Remove script tags and event handlers
            value = value.replaceAll("(?i)<script[^>]*>.*?</script>", "");
            value = value.replaceAll("(?i)<script[^>]*>", "");
            value = value.replaceAll("(?i)</script>", "");
            value = value.replaceAll("(?i)on\\w+\\s*=\\s*\"[^\"]*\"", "");
            value = value.replaceAll("(?i)on\\w+\\s*=\\s*'[^']*'", "");
            value = value.replaceAll("(?i)javascript:", "");
            value = value.replaceAll("(?i)vbscript:", "");
            return value;
        }
    }
}
