CREATE TABLE l_tenant (
    id              BIGINT       NOT NULL,
    tenant_code     VARCHAR(64)  NOT NULL,
    tenant_name     VARCHAR(128) NOT NULL,
    status          VARCHAR(24)  NOT NULL DEFAULT 'ACTIVE',
    created_by      BIGINT       NOT NULL,
    created_at      DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_by      BIGINT       NOT NULL,
    updated_at      DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    deleted         TINYINT(1)   NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    UNIQUE KEY uk_l_tenant_code (tenant_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='租户';

CREATE TABLE l_organization (
    id                  BIGINT       NOT NULL,
    tenant_id           BIGINT       NOT NULL,
    parent_id           BIGINT       NULL,
    organization_code   VARCHAR(64)  NOT NULL,
    organization_name   VARCHAR(128) NOT NULL,
    organization_type   VARCHAR(32)  NOT NULL,
    sort_order          INT          NOT NULL DEFAULT 0,
    status              VARCHAR(24)  NOT NULL DEFAULT 'ACTIVE',
    created_by          BIGINT       NOT NULL,
    created_at          DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_by          BIGINT       NOT NULL,
    updated_at          DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    deleted             TINYINT(1)   NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    UNIQUE KEY uk_l_org_tenant_code (tenant_id, organization_code),
    KEY idx_l_org_tenant_parent (tenant_id, parent_id),
    CONSTRAINT fk_l_org_tenant FOREIGN KEY (tenant_id) REFERENCES l_tenant (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='组织';

CREATE TABLE l_user (
    id                  BIGINT       NOT NULL,
    tenant_id           BIGINT       NOT NULL,
    organization_id     BIGINT       NOT NULL,
    username            VARCHAR(64)  NOT NULL,
    password_hash       VARCHAR(100) NOT NULL,
    display_name        VARCHAR(128) NOT NULL,
    mobile              VARCHAR(32)  NULL,
    email               VARCHAR(128) NULL,
    status              VARCHAR(24)  NOT NULL DEFAULT 'ACTIVE',
    last_login_at       DATETIME(3)  NULL,
    created_by          BIGINT       NOT NULL,
    created_at          DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_by          BIGINT       NOT NULL,
    updated_at          DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    deleted             TINYINT(1)   NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    UNIQUE KEY uk_l_user_tenant_username (tenant_id, username),
    KEY idx_l_user_tenant_org (tenant_id, organization_id),
    CONSTRAINT fk_l_user_tenant FOREIGN KEY (tenant_id) REFERENCES l_tenant (id),
    CONSTRAINT fk_l_user_org FOREIGN KEY (organization_id) REFERENCES l_organization (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='用户';

CREATE TABLE l_role (
    id          BIGINT       NOT NULL,
    tenant_id   BIGINT       NOT NULL,
    role_code   VARCHAR(64)  NOT NULL,
    role_name   VARCHAR(128) NOT NULL,
    status      VARCHAR(24)  NOT NULL DEFAULT 'ACTIVE',
    created_by  BIGINT       NOT NULL,
    created_at  DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_by  BIGINT       NOT NULL,
    updated_at  DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    deleted     TINYINT(1)   NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    UNIQUE KEY uk_l_role_tenant_code (tenant_id, role_code),
    CONSTRAINT fk_l_role_tenant FOREIGN KEY (tenant_id) REFERENCES l_tenant (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='角色';

CREATE TABLE l_permission (
    id                  BIGINT       NOT NULL,
    tenant_id           BIGINT       NOT NULL,
    permission_code     VARCHAR(128) NOT NULL,
    permission_name     VARCHAR(128) NOT NULL,
    resource_type       VARCHAR(32)  NOT NULL,
    action              VARCHAR(32)  NOT NULL,
    created_by          BIGINT       NOT NULL,
    created_at          DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_by          BIGINT       NOT NULL,
    updated_at          DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    deleted             TINYINT(1)   NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    UNIQUE KEY uk_l_permission_tenant_code (tenant_id, permission_code),
    CONSTRAINT fk_l_permission_tenant FOREIGN KEY (tenant_id) REFERENCES l_tenant (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='功能权限';

CREATE TABLE l_user_role (
    tenant_id   BIGINT      NOT NULL,
    user_id     BIGINT      NOT NULL,
    role_id     BIGINT      NOT NULL,
    created_by  BIGINT      NOT NULL,
    created_at  DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (tenant_id, user_id, role_id),
    CONSTRAINT fk_l_user_role_tenant FOREIGN KEY (tenant_id) REFERENCES l_tenant (id),
    CONSTRAINT fk_l_user_role_user FOREIGN KEY (user_id) REFERENCES l_user (id),
    CONSTRAINT fk_l_user_role_role FOREIGN KEY (role_id) REFERENCES l_role (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='用户角色关系';

CREATE TABLE l_role_permission (
    tenant_id       BIGINT      NOT NULL,
    role_id         BIGINT      NOT NULL,
    permission_id   BIGINT      NOT NULL,
    created_by      BIGINT      NOT NULL,
    created_at      DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (tenant_id, role_id, permission_id),
    CONSTRAINT fk_l_role_perm_tenant FOREIGN KEY (tenant_id) REFERENCES l_tenant (id),
    CONSTRAINT fk_l_role_perm_role FOREIGN KEY (role_id) REFERENCES l_role (id),
    CONSTRAINT fk_l_role_perm_permission FOREIGN KEY (permission_id) REFERENCES l_permission (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='角色功能权限关系';

CREATE TABLE l_data_permission (
    id                  BIGINT       NOT NULL,
    tenant_id           BIGINT       NOT NULL,
    role_id             BIGINT       NOT NULL,
    resource_code       VARCHAR(128) NOT NULL,
    scope_type          VARCHAR(32)  NOT NULL,
    scope_expression    VARCHAR(512) NULL,
    created_by          BIGINT       NOT NULL,
    created_at          DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_by          BIGINT       NOT NULL,
    updated_at          DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    deleted             TINYINT(1)   NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    UNIQUE KEY uk_l_data_perm_role_resource (tenant_id, role_id, resource_code),
    KEY idx_l_data_perm_tenant_role (tenant_id, role_id),
    CONSTRAINT fk_l_data_perm_tenant FOREIGN KEY (tenant_id) REFERENCES l_tenant (id),
    CONSTRAINT fk_l_data_perm_role FOREIGN KEY (role_id) REFERENCES l_role (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='数据权限';

CREATE TABLE l_audit_log (
    id              BIGINT       NOT NULL AUTO_INCREMENT,
    tenant_id       BIGINT       NOT NULL,
    operator_id     BIGINT       NULL,
    request_id      VARCHAR(64)  NOT NULL,
    action          VARCHAR(160) NOT NULL,
    resource_type   VARCHAR(64)  NOT NULL,
    resource_id     VARCHAR(128) NULL,
    result          VARCHAR(24)  NOT NULL,
    client_ip       VARCHAR(64)  NULL,
    duration_ms     BIGINT       NOT NULL,
    created_at      DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    KEY idx_l_audit_tenant_time (tenant_id, created_at),
    KEY idx_l_audit_tenant_request (tenant_id, request_id),
    CONSTRAINT fk_l_audit_tenant FOREIGN KEY (tenant_id) REFERENCES l_tenant (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='操作审计日志';
