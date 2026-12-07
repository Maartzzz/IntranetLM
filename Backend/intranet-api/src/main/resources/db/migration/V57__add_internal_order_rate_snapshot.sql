-- Fotografía de la tarifa de transporte aplicada a cada O/S interna.
-- Se conserva como valores históricos; applied_rate_rule_id no tiene FK intencionalmente.
ALTER TABLE internal_service_orders
    ADD COLUMN applied_rate_rule_id BIGINT,
    ADD COLUMN applied_rate_type VARCHAR(15),
    ADD COLUMN applied_rate_billing_unit VARCHAR(20),
    ADD COLUMN applied_rate_price NUMERIC(14,4),
    ADD COLUMN applied_rate_currency VARCHAR(3),
    ADD COLUMN applied_rate_service_date DATE,
    ADD COLUMN applied_rate_match_level VARCHAR(40),
    ADD COLUMN applied_rate_client_name VARCHAR(180),
    ADD COLUMN applied_rate_origin_zone_name VARCHAR(120),
    ADD COLUMN applied_rate_destination_zone_name VARCHAR(120),
    ADD COLUMN applied_rate_cargo_type_name VARCHAR(120),
    ADD COLUMN applied_rate_operation_type VARCHAR(20),
    ADD COLUMN applied_rate_weight_kg NUMERIC(14,3),
    ADD COLUMN applied_rate_volume_m3 NUMERIC(14,3);

ALTER TABLE internal_service_orders
    ADD CONSTRAINT ck_iso_applied_rate_currency
        CHECK (applied_rate_currency IS NULL OR applied_rate_currency IN ('PEN','USD')),
    ADD CONSTRAINT ck_iso_applied_rate_price
        CHECK (applied_rate_price IS NULL OR applied_rate_price > 0);
