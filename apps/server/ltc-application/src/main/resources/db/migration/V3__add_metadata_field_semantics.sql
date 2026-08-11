ALTER TABLE l_meta_field
    ADD COLUMN semantic_json JSON NULL COMMENT '字段来源、集合、精度及依赖等声明式业务语义' AFTER display_json;
