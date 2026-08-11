package com.tranyu.ltc.foundation.context;

import com.tranyu.ltc.foundation.api.ApiResponse;
import tools.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Set;
import java.util.UUID;

@Component("ltcRequestContextFilter")
@Order(Ordered.HIGHEST_PRECEDENCE)
public class RequestContextFilter extends OncePerRequestFilter {
    public static final String TENANT_HEADER = "X-Tenant-Id";
    public static final String REQUEST_ID_HEADER = "X-Request-Id";
    private static final Set<String> PUBLIC_PATHS = Set.of("/actuator/health", "/ltc/v1.0/public/ready");

    private final ObjectMapper objectMapper;

    public RequestContextFilter(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String requestId = normalizeRequestId(request.getHeader(REQUEST_ID_HEADER));
        request.setAttribute("requestId", requestId);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setHeader(REQUEST_ID_HEADER, requestId);
        MDC.put("requestId", requestId);

        try {
            if (!isPublic(request.getRequestURI())) {
                Long tenantId = parseTenantId(request.getHeader(TENANT_HEADER));
                if (tenantId == null) {
                    writeMissingTenant(response, requestId);
                    return;
                }
                TenantContext.set(tenantId);
                MDC.put("tenantId", String.valueOf(tenantId));
            }
            chain.doFilter(request, response);
        } finally {
            TenantContext.clear();
            MDC.clear();
        }
    }

    private boolean isPublic(String path) {
        return PUBLIC_PATHS.stream().anyMatch(path::startsWith);
    }

    private Long parseTenantId(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            long value = Long.parseLong(raw);
            return value > 0 ? value : null;
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    private String normalizeRequestId(String requestId) {
        if (requestId == null || requestId.isBlank() || requestId.length() > 64) {
            return UUID.randomUUID().toString();
        }
        String normalized = requestId.replaceAll("[^A-Za-z0-9._-]", "");
        return normalized.isBlank() ? UUID.randomUUID().toString() : normalized;
    }

    private void writeMissingTenant(HttpServletResponse response, String requestId) throws IOException {
        response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        objectMapper.writeValue(response.getWriter(),
                ApiResponse.failure("TENANT_REQUIRED", "请求缺少有效租户标识", requestId));
    }
}
