-- A11: código público opaco para el fotocheck; la PK numérica se conserva.
ALTER TABLE fotochecks ADD COLUMN IF NOT EXISTS codigo_publico VARCHAR(16);

-- Backfill idempotente de credenciales ya emitidas (16 caracteres A-F/0-9).
DO $$
DECLARE
    fila RECORD;
BEGIN
    FOR fila IN SELECT codigo FROM fotochecks WHERE codigo_publico IS NULL LOOP
        UPDATE fotochecks
           SET codigo_publico = upper(substr(md5(random()::text || clock_timestamp()::text), 1, 16))
         WHERE codigo = fila.codigo;
    END LOOP;
END $$;

CREATE UNIQUE INDEX IF NOT EXISTS uk_fotochecks_codigo_publico
    ON fotochecks (codigo_publico);

ALTER TABLE fotochecks ALTER COLUMN codigo_publico SET NOT NULL;

INSERT INTO migraciones_aplicadas (id, aplicada_en, detalle)
VALUES ('A11-codigo-publico-fotocheck', NOW(), 'aplicada manualmente')
ON CONFLICT (id) DO NOTHING;
