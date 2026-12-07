ALTER TABLE driver_vehicle_assignments
    ADD COLUMN IF NOT EXISTS habitual BOOLEAN NOT NULL DEFAULT FALSE;


-- La misma pareja chofer/unidad no puede repetirse en asignaciones abiertas.
CREATE UNIQUE INDEX IF NOT EXISTS uq_dva_driver_vehicle_active
    ON driver_vehicle_assignments(driver_id, vehicle_id)
    WHERE end_at IS NULL;

-- Una unidad puede tener varios choferes asignados, pero solo una referencia habitual vigente.
CREATE UNIQUE INDEX IF NOT EXISTS uq_dva_vehicle_habitual_active
    ON driver_vehicle_assignments(vehicle_id)
    WHERE end_at IS NULL AND habitual = TRUE;

ALTER TABLE internal_service_orders
    ADD COLUMN IF NOT EXISTS assigned_driver_id BIGINT REFERENCES drivers(id);
ALTER TABLE internal_service_orders
    ADD COLUMN IF NOT EXISTS assigned_driver_username_snapshot VARCHAR(80);
ALTER TABLE internal_service_orders
    ADD COLUMN IF NOT EXISTS assigned_driver_name_snapshot VARCHAR(160);
CREATE INDEX IF NOT EXISTS ix_internal_service_orders_assigned_driver
    ON internal_service_orders(assigned_driver_id);
