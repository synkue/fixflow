-- 工单补充客户签署信息（与 WkoOrder 实体字段对应）
ALTER TABLE wko_order
    ADD COLUMN IF NOT EXISTS sign_name VARCHAR(64),
    ADD COLUMN IF NOT EXISTS signed_at TIMESTAMPTZ;
