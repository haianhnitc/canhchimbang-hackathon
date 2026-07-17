package vn.eduone.logging;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.ContentCachingRequestWrapper;
import org.springframework.web.util.ContentCachingResponseWrapper;

import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;

@Component
public class EndpointLokiLoggingFilter extends OncePerRequestFilter {

    private static final int MAX_BODY_LENGTH = 8_000;

    private final LokiLoggerUtil lokiLoggerUtil;
    private final SensitiveDataMasker sensitiveDataMasker;

    public EndpointLokiLoggingFilter(LokiLoggerUtil lokiLoggerUtil,
                                     SensitiveDataMasker sensitiveDataMasker) {
        this.lokiLoggerUtil = lokiLoggerUtil;
        this.sensitiveDataMasker = sensitiveDataMasker;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        ContentCachingRequestWrapper wrappedRequest = new ContentCachingRequestWrapper(request, MAX_BODY_LENGTH);
        ContentCachingResponseWrapper wrappedResponse = new ContentCachingResponseWrapper(response);

        try {
            filterChain.doFilter(wrappedRequest, wrappedResponse);
            lokiLoggerUtil.info(EndpointLokiLoggingFilter.class,
                    "HTTP request completed",
                    lokiLoggerUtil.context(
                            "httpMethod", request.getMethod(),
                            "path", request.getRequestURI(),
                            "queryString", request.getQueryString(),
                            "requestBody", extractRequestBody(wrappedRequest),
                            "statusCode", wrappedResponse.getStatus(),
                            "responseBody", extractResponseBody(wrappedResponse)
                    ));
        } catch (Exception ex) {
            lokiLoggerUtil.error(EndpointLokiLoggingFilter.class,
                    "HTTP request failed",
                    lokiLoggerUtil.context(
                            "httpMethod", request.getMethod(),
                            "path", request.getRequestURI(),
                            "queryString", request.getQueryString(),
                            "requestBody", extractRequestBody(wrappedRequest),
                            "statusCode", HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                            "responseBody", extractResponseBody(wrappedResponse)
                    ),
                    ex);
            throw ex;
        } finally {
            wrappedResponse.copyBodyToResponse();
        }
    }

    private String extractRequestBody(ContentCachingRequestWrapper request) {
        byte[] content = request.getContentAsByteArray();
        if (content == null || content.length == 0) {
            return "";
        }
        if (!isTextLikeContent(request.getContentType())) {
            return "[non-text body omitted]";
        }

        Charset charset = StandardCharsets.UTF_8;
        String encoding = request.getCharacterEncoding();
        if (encoding != null && !encoding.isBlank()) {
            try {
                charset = Charset.forName(encoding);
            } catch (Exception ignored) {
                charset = StandardCharsets.UTF_8;
            }
        }

        String body = sensitiveDataMasker.maskText(new String(content, charset));
        if (body.length() <= MAX_BODY_LENGTH) {
            return body;
        }
        return body.substring(0, MAX_BODY_LENGTH) + "...[truncated]";
    }

    private String extractResponseBody(ContentCachingResponseWrapper response) {
        byte[] content = response.getContentAsByteArray();
        if (content == null || content.length == 0) {
            return "";
        }
        if (!isTextLikeContent(response.getContentType())) {
            return "[non-text body omitted]";
        }

        Charset charset = StandardCharsets.UTF_8;
        String encoding = response.getCharacterEncoding();
        if (encoding != null && !encoding.isBlank()) {
            try {
                charset = Charset.forName(encoding);
            } catch (Exception ignored) {
                charset = StandardCharsets.UTF_8;
            }
        }

        String body = sensitiveDataMasker.maskText(new String(content, charset));
        if (body.length() <= MAX_BODY_LENGTH) {
            return body;
        }
        return body.substring(0, MAX_BODY_LENGTH) + "...[truncated]";
    }

    private boolean isTextLikeContent(String contentType) {
        if (contentType == null || contentType.isBlank()) {
            return true;
        }
        String normalized = contentType.toLowerCase();
        return normalized.startsWith(MediaType.APPLICATION_JSON_VALUE)
                || normalized.startsWith(MediaType.APPLICATION_XML_VALUE)
                || normalized.startsWith(MediaType.APPLICATION_FORM_URLENCODED_VALUE)
                || normalized.startsWith(MediaType.TEXT_PLAIN_VALUE)
                || normalized.startsWith(MediaType.TEXT_HTML_VALUE)
                || normalized.startsWith("text/");
    }
}
