package com.bgl.back_note.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.util.StreamUtils;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.ContentCachingRequestWrapper;
import org.springframework.web.util.ContentCachingResponseWrapper;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

@Configuration
public class LoggingConfig {

    private static final Logger log = LoggerFactory.getLogger(LoggingConfig.class);
    private static final int MAX_LOG_LENGTH = 10_000;

    // ---------- 1) JSON reçu et renvoyé par back-note (entrant) ----------

    @Bean
    OncePerRequestFilter jsonLoggingFilter() {
        return new OncePerRequestFilter() {
            @Override
            protected void doFilterInternal(HttpServletRequest request,
                                            HttpServletResponse response,
                                            FilterChain chain) throws ServletException, IOException {
                if (!log.isDebugEnabled()) {
                    chain.doFilter(request, response);
                    return;
                }

                var wrappedRequest = new LoggingRequestWrapper(request);
                var wrappedResponse = new ContentCachingResponseWrapper(response);
                try {
                    chain.doFilter(wrappedRequest, wrappedResponse);
                } finally {
                    try {
                        String uri = request.getRequestURI()
                                + (request.getQueryString() != null ? "?" + request.getQueryString() : "");
                        log.debug("⇐ REÇU  {} {} body={}", request.getMethod(), uri,
                                LoggingConfig.toString(wrappedRequest.getContentAsByteArray())
                                        + (wrappedRequest.isOverflow() ? "…(tronqué)" : ""));
                        log.debug("⇒ RENVOYÉ {} {} status={} body={}", request.getMethod(), uri,
                                wrappedResponse.getStatus(),
                                LoggingConfig.toString(wrappedResponse.getContentAsByteArray()));
                    } finally {
                        wrappedResponse.copyBodyToResponse();
                    }
                }
            }
        };
    }

    // ---------- 2) JSON émis vers les autres backends (sortant) ----------

    @Bean
    ClientHttpRequestInterceptor outgoingJsonLoggingInterceptor() {
        return (request, body, execution) -> {
            if (!log.isDebugEnabled()) {
                return execution.execute(request, body);
            }

            log.debug("→ ÉMIS  {} {} body={}", request.getMethod(), request.getURI(),
                    toString(body));

            ClientHttpResponse response = execution.execute(request, body);
            try {
                byte[] responseBody = StreamUtils.copyToByteArray(response.getBody());
                log.debug("← REÇU en réponse de {} status={} body={}", request.getURI(),
                        response.getStatusCode(), toString(responseBody));
                return new CachedClientHttpResponse(response, responseBody);
            } catch (IOException | RuntimeException | Error ex) {
                response.close();
                throw ex;
            }
        };
    }

    // ---------- utilitaires ----------

    private static String toString(byte[] content) {
        if (content == null || content.length == 0) {
            return "<vide>";
        }
        String text = new String(content, StandardCharsets.UTF_8);
        return text.length() > MAX_LOG_LENGTH
                ? text.substring(0, MAX_LOG_LENGTH) + "…(tronqué)"
                : text;
    }

    private static class LoggingRequestWrapper extends ContentCachingRequestWrapper {
        private boolean overflow;

        LoggingRequestWrapper(HttpServletRequest request) {
            super(request, MAX_LOG_LENGTH);
        }

        @Override
        protected void handleContentOverflow(int contentCacheLimit) {
            overflow = true;
        }

        boolean isOverflow() {
            return overflow;
        }
    }

    private static class CachedClientHttpResponse implements ClientHttpResponse {
        private final ClientHttpResponse delegate;
        private final byte[] body;

        CachedClientHttpResponse(ClientHttpResponse delegate, byte[] body) {
            this.delegate = delegate;
            this.body = body;
        }

        @Override public HttpStatusCode getStatusCode() throws IOException { return delegate.getStatusCode(); }
        @Override public String getStatusText() throws IOException { return delegate.getStatusText(); }
        @Override public HttpHeaders getHeaders() { return delegate.getHeaders(); }
        @Override public InputStream getBody() { return new ByteArrayInputStream(body); }
        @Override public void close() { delegate.close(); }
    }
}