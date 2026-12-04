-- =============================================================================
-- Catálogo inicial para que una base recién creada (p. ej. un RDS nuevo) ya
-- permita crear pedidos. Idempotente: no duplica un SKU que ya exista.
-- =============================================================================
INSERT INTO productos (sku, nombre, descripcion, precio, stock, activo)
SELECT v.sku, v.nombre, v.descripcion, v.precio, v.stock, TRUE
FROM (VALUES
    ('NB-001',  'Notebook 14"',        'Notebook 16 GB RAM, 512 GB SSD', 649990.00, 15),
    ('MON-001', 'Monitor 27"',         'Monitor IPS 2K 75 Hz',           219990.00, 25),
    ('TEC-001', 'Teclado mecánico',    'Teclado switches rojos, español', 49990.00, 40),
    ('MOU-001', 'Mouse inalámbrico',   'Mouse ergonómico 2.4 GHz',        19990.00, 60),
    ('AUD-001', 'Audífonos Bluetooth', 'Cancelación de ruido activa',     89990.00, 30)
) AS v (sku, nombre, descripcion, precio, stock)
WHERE NOT EXISTS (SELECT 1 FROM productos p WHERE p.sku = v.sku);
