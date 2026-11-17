-- Periodo flexible para presupuestos: agrega periodicidad/fecha_inicio/fecha_fin,
-- migra los presupuestos existentes como MENSUAL (derivando el rango desde mes/anio),
-- y cambia la restriccion de unicidad de (usuario_id, nombre_categoria, mes, anio) a
-- (usuario_id, nombre_categoria, fecha_inicio, fecha_fin).
--
-- V1 (esquema_inicial) describe el estado previo a esta migracion. En la base real (que
-- ya tenia ese esquema, creado por Hibernate ddl-auto=update antes de Flyway),
-- baseline-on-migrate marca V1 como aplicado SIN ejecutarlo. En una base nueva/vacia,
-- V1 si se ejecuta primero, y esta migracion parte del mismo punto en ambos casos.

-- 1. Columnas nuevas, nullable por ahora: la tabla ya tiene filas sin valor para estas
--    columnas, asi que no pueden ser NOT NULL todavia (eso rompe el ALTER TABLE).
ALTER TABLE presupuestos ADD COLUMN periodicidad VARCHAR(20);
ALTER TABLE presupuestos ADD COLUMN fecha_inicio DATE;
ALTER TABLE presupuestos ADD COLUMN fecha_fin DATE;

-- 2. Backfill: todo presupuesto existente se trata como MENSUAL, derivando el rango de
--    su mes/anio actual.
--    make_date(anio, mes, 1)                                  -> primer dia del mes.
--    make_date(anio, mes, 1) + 1 mes - 1 dia                   -> ultimo dia del mes
--    (maneja meses de 28/29/30/31 dias y anios bisiestos correctamente, sin logica
--    propia: es aritmetica de fechas nativa de Postgres).
UPDATE presupuestos
SET periodicidad = 'MENSUAL',
    fecha_inicio = make_date(anio, mes, 1),
    fecha_fin = (make_date(anio, mes, 1) + INTERVAL '1 month' - INTERVAL '1 day')::date;

-- 3. Con todas las filas ya pobladas, estas 3 columnas pasan a ser obligatorias.
ALTER TABLE presupuestos ALTER COLUMN periodicidad SET NOT NULL;
ALTER TABLE presupuestos ALTER COLUMN fecha_inicio SET NOT NULL;
ALTER TABLE presupuestos ALTER COLUMN fecha_fin SET NOT NULL;

-- 4. mes/anio dejan de ser obligatorios: solo se completan cuando periodicidad = MENSUAL
--    (QUINCENAL/PERSONALIZADO los dejan en NULL; fecha_inicio/fecha_fin son la fuente de
--    verdad del periodo para todos los casos).
ALTER TABLE presupuestos ALTER COLUMN mes DROP NOT NULL;
ALTER TABLE presupuestos ALTER COLUMN anio DROP NOT NULL;

-- 5. La unicidad pasa a ser por rango de fechas real, no por mes/anio calendario
--    (dos presupuestos quincenales del mismo mes ya no son "iguales" entre si).
ALTER TABLE presupuestos DROP CONSTRAINT uk_presupuesto_usuario_categoria_periodo;
ALTER TABLE presupuestos
    ADD CONSTRAINT uk_presupuesto_usuario_categoria_rango
    UNIQUE (usuario_id, nombre_categoria, fecha_inicio, fecha_fin);

-- 6. Invariantes a nivel de base de datos (ademas de la validacion en la aplicacion):
--    el rango nunca puede estar invertido, y periodicidad solo acepta los 3 valores
--    validos del enum.
ALTER TABLE presupuestos
    ADD CONSTRAINT ck_presupuesto_rango_valido CHECK (fecha_fin >= fecha_inicio);

ALTER TABLE presupuestos
    ADD CONSTRAINT ck_presupuesto_periodicidad
    CHECK (periodicidad IN ('MENSUAL', 'QUINCENAL', 'PERSONALIZADO'));
