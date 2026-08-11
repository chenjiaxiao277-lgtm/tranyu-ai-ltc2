package com.tranyu.ltc.foundation.audit;

import com.tranyu.ltc.foundation.context.TenantContext;
import com.tranyu.ltc.foundation.persistence.AuditLogMapper;
import com.tranyu.ltc.foundation.security.TenantPrincipal;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
public class AuditInterceptor implements HandlerInterceptor {
    private static final Logger log = LoggerFactory.getLogger(AuditInterceptor.class);
    private static final String START_ATTRIBUTE = AuditInterceptor.class.getName() + ".start";

    private final AuditLogMapper auditLogMapper;

    public AuditInterceptor(AuditLogMapper auditLogMapper) {
        this.auditLogMapper = auditLogMapper;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        request.setAttribute(START_ATTRIBUTE, System.nanoTime());
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        TenantContext.currentTenantId().ifPresent(tenantId -> {
            try {
                Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
                Long operatorId = authentication != null && authentication.getPrincipal() instanceof TenantPrincipal principal
                        ? principal.userId() : null;
                long started = (long) request.getAttribute(START_ATTRIBUTE);
                long durationMs = (System.nanoTime() - started) / 1_000_000;
                auditLogMapper.insert(tenantId, operatorId, String.valueOf(request.getAttribute("requestId")),
                        request.getMethod() + " " + request.getRequestURI(), "HTTP", null,
                        response.getStatus() < 400 ? "SUCCESS" : "FAILURE", clientIp(request), durationMs);
            } catch (RuntimeException auditFailure) {
                log.error("Failed to persist audit log", auditFailure);
            }
        });
    }

    private String clientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        return forwarded == null || forwarded.isBlank()
                ? request.getRemoteAddr()
                : forwarded.split(",", 2)[0].trim();
    }
}
