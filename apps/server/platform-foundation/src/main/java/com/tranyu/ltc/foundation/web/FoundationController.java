package com.tranyu.ltc.foundation.web;

import com.tranyu.ltc.foundation.api.ApiResponse;
import com.tranyu.ltc.foundation.service.FoundationQueryService;
import com.tranyu.ltc.foundation.security.TenantPrincipal;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/ltc/v1.0/foundation")
public class FoundationController {
    private final FoundationQueryService service;

    public FoundationController(FoundationQueryService service) {
        this.service = service;
    }

    @GetMapping("/tenant")
    public ApiResponse<?> tenant(HttpServletRequest request) {
        return ApiResponse.success(service.currentTenant(), requestId(request));
    }

    @GetMapping("/organizations")
    @PreAuthorize("hasAuthority('foundation:organization:read')")
    public ApiResponse<?> organizations(HttpServletRequest request) {
        return ApiResponse.success(service.organizations(), requestId(request));
    }

    @GetMapping("/users")
    @PreAuthorize("hasAuthority('foundation:user:read')")
    public ApiResponse<?> users(@RequestParam(defaultValue = "1") int page,
                                @RequestParam(defaultValue = "20") int pageSize,
                                HttpServletRequest request) {
        return ApiResponse.success(service.users(page, pageSize), requestId(request));
    }

    @GetMapping("/roles")
    @PreAuthorize("hasAuthority('foundation:role:read')")
    public ApiResponse<?> roles(HttpServletRequest request) {
        return ApiResponse.success(service.roles(), requestId(request));
    }

    @GetMapping("/data-permissions")
    @PreAuthorize("hasAuthority('foundation:data-permission:read')")
    public ApiResponse<?> dataPermissions(HttpServletRequest request) {
        return ApiResponse.success(service.dataPermissions(), requestId(request));
    }

    @GetMapping("/audits")
    @PreAuthorize("hasAuthority('foundation:audit:read')")
    public ApiResponse<?> audits(@RequestParam(defaultValue = "20") int size, HttpServletRequest request) {
        return ApiResponse.success(service.recentAudits(size), requestId(request));
    }

    @GetMapping("/me")
    public ApiResponse<?> me(org.springframework.security.core.Authentication authentication,
                             HttpServletRequest request) {
        TenantPrincipal principal = (TenantPrincipal) authentication.getPrincipal();
        return ApiResponse.success(Map.of(
                "userId", principal.userId(),
                "tenantId", principal.tenantId(),
                "organizationId", principal.organizationId(),
                "username", principal.getUsername(),
                "authorities", authentication.getAuthorities()), requestId(request));
    }

    private String requestId(HttpServletRequest request) {
        return String.valueOf(request.getAttribute("requestId"));
    }
}
