ALTER TABLE roles ADD COLUMN edicion_labores_global BOOLEAN NOT NULL DEFAULT FALSE;
UPDATE roles SET edicion_labores_global = TRUE WHERE nombre = 'JEFE_CAMPO';
