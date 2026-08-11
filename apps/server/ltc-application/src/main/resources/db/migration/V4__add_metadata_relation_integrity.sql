ALTER TABLE l_meta_relation
    ADD COLUMN inverse_relation_id BIGINT NULL COMMENT '反向关系ID' AFTER display_field_code,
    ADD UNIQUE KEY uk_meta_relation_inverse (inverse_relation_id),
    ADD CONSTRAINT fk_meta_relation_inverse
        FOREIGN KEY (inverse_relation_id) REFERENCES l_meta_relation (id);
