package vn.eduone.logging;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import vn.eduone.auth.config.CustomUserDetails;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class LokiLoggerUtil {

    private final RestClient lokiRestClient;
    private final LokiProperties lokiProperties;
    private final ObjectMapper objectMapper;
    private final Environment environment;
    private final SensitiveDataMasker sensitiveDataMasker;

    public void trace(Class<?> source, String message) {
        log(LogLevel.TRACE, source, message, null, null);
    }

    public void debug(Class<?> source, String message) {
        log(LogLevel.DEBUG, source, message, null, null);
    }

    public void info(Class<?> source, String message) {
        log(LogLevel.INFO, source, message, null, null);
    }

    public void warn(Class<?> source, String message) {
        log(LogLevel.WARN, source, message, null, null);
    }

    public void error(Class<?> source, String message) {
        log(LogLevel.ERROR, source, message, null, null);
    }

    public void trace(Class<?> source, String message, Map<String, Object> context) {
        log(LogLevel.TRACE, source, message, context, null);
    }

    public void debug(Class<?> source, String message, Map<String, Object> context) {
        log(LogLevel.DEBUG, source, message, context, null);
    }

    public void info(Class<?> source, String message, Map<String, Object> context) {
        log(LogLevel.INFO, source, message, context, null);
    }

    public void warn(Class<?> source, String message, Map<String, Object> context) {
        log(LogLevel.WARN, source, message, context, null);
    }

    public void error(Class<?> source, String message, Map<String, Object> context) {
        log(LogLevel.ERROR, source, message, context, null);
    }

    public void error(Class<?> source, String message, Throwable throwable) {
        log(LogLevel.ERROR, source, message, null, throwable);
    }

    public void warn(Class<?> source, String message, Throwable throwable) {
        log(LogLevel.WARN, source, message, null, throwable);
    }

    public void warn(Class<?> source, String message, Map<String, Object> context, Throwable throwable) {
        log(LogLevel.WARN, source, message, context, throwable);
    }

    public void error(Class<?> source, String message, Map<String, Object> context, Throwable throwable) {
        log(LogLevel.ERROR, source, message, context, throwable);
    }

    public Map<String, Object> context(Object... keyValues) {
        if (keyValues == null || keyValues.length == 0) {
            return Map.of();
        }
        if (keyValues.length % 2 != 0) {
            throw new IllegalArgumentException("Context keyValues must have an even number of items");
        }

        Map<String, Object> context = new LinkedHashMap<>();
        for (int i = 0; i < keyValues.length; i += 2) {
            context.put(String.valueOf(keyValues[i]), keyValues[i + 1]);
        }
        return context;
    }

    public void log(LogLevel level, Class<?> source, String message,
                    Map<String, Object> context, Throwable throwable) {
        if (!lokiProperties.isEnabled()) {
            return;
        }
        if (lokiProperties.getUrl() == null || lokiProperties.getUrl().isBlank()) {
            log.debug("Skipping Loki log push because loki.url is not configured");
            return;
        }

        String loggerName = source != null ? source.getSimpleName() : "UnknownSource";
        try {
            lokiRestClient.post()
                    .uri(lokiProperties.getPushPath())
                    .contentType(MediaType.APPLICATION_JSON)
                    .headers(headers -> applyTenantHeader(headers))
                    .body(buildPushRequest(level, loggerName, message, context, throwable))
                    .retrieve()
                    .toBodilessEntity();
        } catch (Exception ex) {
            log.warn("Failed to push log to Loki: {}", ex.getMessage());
        }
    }

    private Map<String, Object> buildPushRequest(LogLevel level, String loggerName, String message,
                                                 Map<String, Object> context, Throwable throwable) {
        Map<String, String> labels = new LinkedHashMap<>();
        labels.put("application", resolveApplicationName());
        labels.put("environment", lokiProperties.getEnvironment());
        labels.put("level", level.name());
        labels.put("logger", loggerName);
        String requestId = RequestIdContext.get();
        if (requestId != null && !requestId.isBlank()) {
            labels.put("requestId", requestId);
        }
        String userId = resolveAuthenticatedUserId();
        if (userId != null && !userId.isBlank()) {
            labels.put("user_id", userId);
        }

        Map<String, Object> logEntry = new LinkedHashMap<>();
        logEntry.put("timestamp", Instant.now().toString());
        logEntry.put("level", level.name());
        logEntry.put("logger", loggerName);
        logEntry.put("thread", Thread.currentThread().getName());
        logEntry.put("message", message);
        if (requestId != null && !requestId.isBlank()) {
            logEntry.put("requestId", requestId);
        }
        if (userId != null && !userId.isBlank()) {
            logEntry.put("user_id", userId);
        }
        if (context != null && !context.isEmpty()) {
            logEntry.put("context", sensitiveDataMasker.maskContext(context));
        }
        if (throwable != null) {
            logEntry.put("exception", throwable.getClass().getName());
            logEntry.put("stackTrace", stackTraceOf(throwable));
        }

        return Map.of(
                "streams", List.of(Map.of(
                        "stream", labels,
                        "values", List.of(List.of(nowInEpochNanos(), toJson(logEntry)))
                ))
        );
    }

    private void applyTenantHeader(HttpHeaders headers) {
        if (lokiProperties.getTenantId() != null && !lokiProperties.getTenantId().isBlank()) {
            headers.set("X-Scope-OrgID", lokiProperties.getTenantId());
        }
    }

    private String nowInEpochNanos() {
        Instant now = Instant.now();
        long epochNanos = now.getEpochSecond() * 1_000_000_000L + now.getNano();
        return String.valueOf(epochNanos);
    }

    private String resolveApplicationName() {
        String applicationName = environment.getProperty("spring.application.name");
        if (applicationName == null || applicationName.isBlank()) {
            return "application";
        }
        return applicationName.replace(' ', '_');
    }

    private String resolveAuthenticatedUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {
            return null;
        }

        Object principal = authentication.getPrincipal();
        if (principal instanceof CustomUserDetails userDetails && userDetails.getUser() != null
                && userDetails.getUser().getId() != null) {
            return userDetails.getUser().getId().toString();
        }
        return null;
    }

    private String toJson(Map<String, Object> payload) {
        try {
            return objectMapper.writeValueAsString(payload);
        } catch (JsonProcessingException ex) {
            return "{\"message\":\"Failed to serialize Loki log payload\"}";
        }
    }

    private String stackTraceOf(Throwable throwable) {
        StringWriter stringWriter = new StringWriter();
        PrintWriter printWriter = new PrintWriter(stringWriter);
        throwable.printStackTrace(printWriter);
        printWriter.flush();
        return stringWriter.toString();
    }
}
