-- =============================================================================
-- La API acepta descripciones de hasta 500 caracteres (@Size(max = 500) en
-- ProductoRequest), pero la columna era VARCHAR(255): una descripción de 256-500
-- caracteres pasaba la validación y fallaba en la base con HTTP 500.
-- =============================================================================
ALTER TABLE productos ALTER COLUMN descripcion SET DATA TYPE VARCHAR(500);
