package com.tranyu.ltc.bootstrap;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

@Component
@EnableConfigurationProperties(BootstrapAdminRunner.BootstrapProperties.class)
public class BootstrapAdminRunner implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(BootstrapAdminRunner.class);
    private static final List<String> ADMIN_PERMISSIONS = List.of(
            "foundation:organization:read",
            "foundation:user:read",
            "foundation:role:read",
            "foundation:data-permission:read",
            "foundation:audit:read",
            "metadata:model:read",
            "metadata:model:write",
            "metadata:version:validate",
            "metadata:version:submit",
            "metadata:version:approve",
            "metadata:version:publish",
            "metadata:version:rollback",
            "metadata:record:read",
            "metadata:record:write",
            "metadata:package:export",
            "metadata:package:import",
            "metadata:audit:read");

    private final JdbcTemplate jdbcTemplate;
    private final PasswordEncoder passwordEncoder;
    private final BootstrapProperties properties;

    public BootstrapAdminRunner(JdbcTemplate jdbcTemplate, PasswordEncoder passwordEncoder,
                                BootstrapProperties properties) {
        this.jdbcTemplate = jdbcTemplate;
        this.passwordEncoder = passwordEncoder;
        this.properties = properties;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (!properties.enabled()) {
            return;
        }
        if (properties.password() == null || properties.password().length() < 12) {
            throw new IllegalStateException("LTC_BOOTSTRAP_ADMIN_PASSWORD must contain at least 12 characters");
        }

        jdbcTemplate.update("""
                INSERT INTO l_tenant (id, tenant_code, tenant_name, status, created_by, updated_by)
                VALUES (?, ?, ?, 'ACTIVE', 0, 0)
                ON DUPLICATE KEY UPDATE tenant_name = VALUES(tenant_name), updated_at = CURRENT_TIMESTAMP
                """, properties.tenantId(), properties.tenantCode(), properties.tenantName());

        jdbcTemplate.update("""
                INSERT INTO l_organization
                    (id, tenant_id, parent_id, organization_code, organization_name, organization_type,
                     sort_order, status, created_by, updated_by)
                VALUES (?, ?, NULL, 'ROOT', ?, 'COMPANY', 0, 'ACTIVE', 0, 0)
                ON DUPLICATE KEY UPDATE organization_name = VALUES(organization_name), updated_at = CURRENT_TIMESTAMP
                """, properties.tenantId(), properties.tenantId(), properties.tenantName());

        jdbcTemplate.update("""
                INSERT INTO l_role (id, tenant_id, role_code, role_name, status, created_by, updated_by)
                VALUES (?, ?, 'TENANT_ADMIN', '租户管理员', 'ACTIVE', 0, 0)
                ON DUPLICATE KEY UPDATE role_name = VALUES(role_name), updated_at = CURRENT_TIMESTAMP
                """, properties.tenantId(), properties.tenantId());

        jdbcTemplate.update("""
                INSERT INTO l_user
                    (id, tenant_id, organization_id, username, password_hash, display_name, status, created_by, updated_by)
                VALUES (?, ?, ?, ?, ?, '租户管理员', 'ACTIVE', 0, 0)
                ON DUPLICATE KEY UPDATE password_hash = VALUES(password_hash), updated_at = CURRENT_TIMESTAMP
                """, properties.tenantId(), properties.tenantId(), properties.tenantId(), properties.username(),
                passwordEncoder.encode(properties.password()));

        jdbcTemplate.update("""
                INSERT IGNORE INTO l_user_role (tenant_id, user_id, role_id, created_by)
                VALUES (?, ?, ?, 0)
                """, properties.tenantId(), properties.tenantId(), properties.tenantId());

        jdbcTemplate.update("""
                INSERT INTO l_data_permission
                    (id, tenant_id, role_id, resource_code, scope_type, scope_expression, created_by, updated_by)
                VALUES (?, ?, ?, 'foundation:user', 'ALL', NULL, 0, 0)
                ON DUPLICATE KEY UPDATE scope_type = 'ALL', scope_expression = NULL, updated_at = CURRENT_TIMESTAMP
                """, properties.tenantId(), properties.tenantId(), properties.tenantId());

        for (int index = 0; index < ADMIN_PERMISSIONS.size(); index++) {
            long permissionId = properties.tenantId() * 100 + index + 1;
            String permissionCode = ADMIN_PERMISSIONS.get(index);
            String permissionAction = permissionCode.substring(permissionCode.lastIndexOf(':') + 1)
                    .toUpperCase(Locale.ROOT);
            jdbcTemplate.update("""
                    INSERT INTO l_permission
                        (id, tenant_id, permission_code, permission_name, resource_type, action, created_by, updated_by)
                    VALUES (?, ?, ?, ?, 'API', ?, 0, 0)
                    ON DUPLICATE KEY UPDATE permission_name = VALUES(permission_name), action = VALUES(action),
                                            updated_at = CURRENT_TIMESTAMP
                    """, permissionId, properties.tenantId(), permissionCode, permissionCode, permissionAction);
            jdbcTemplate.update("""
                    INSERT IGNORE INTO l_role_permission (tenant_id, role_id, permission_id, created_by)
                    VALUES (?, ?, ?, 0)
                    """, properties.tenantId(), properties.tenantId(), permissionId);
        }
        log.info("Bootstrap tenant administrator ensured for tenantCode={}, username={}",
                properties.tenantCode(), properties.username());
    }

    @ConfigurationProperties(prefix = "ltc.bootstrap-admin")
    public record BootstrapProperties(boolean enabled, long tenantId, String tenantCode,
                                      String tenantName, String username, String password) {
    }
}
