package com.tranyu.ltc.foundation.audit;

import org.springframework.context.annotation.Configuration;
import com.tranyu.ltc.foundation.security.TenantGuardInterceptor;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfiguration implements WebMvcConfigurer {
    private final AuditInterceptor auditInterceptor;
    private final TenantGuardInterceptor tenantGuardInterceptor;

    public WebConfiguration(AuditInterceptor auditInterceptor, TenantGuardInterceptor tenantGuardInterceptor) {
        this.auditInterceptor = auditInterceptor;
        this.tenantGuardInterceptor = tenantGuardInterceptor;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(tenantGuardInterceptor).addPathPatterns("/ltc/v1.0/**");
        registry.addInterceptor(auditInterceptor).addPathPatterns("/ltc/v1.0/**");
    }
}
