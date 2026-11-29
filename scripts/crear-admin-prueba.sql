-- Cuenta administrativa de prueba para validar el panel /admin/dashboard.
-- Contraseña en texto plano: Admin123 (BCrypt guardado abajo).
-- Ejecutar una sola vez con: psql -h localhost -p 5433 -U postgres -d congreso_smart_city -f scripts/crear-admin-prueba.sql

DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM usuarios
               WHERE correo = 'admin@smartcity.test' OR identificacion = '87654321') THEN
        RAISE NOTICE 'La cuenta de prueba ya existe; no se inserto nada.';
    ELSE
        WITH nuevo AS (
            INSERT INTO usuarios (
                nombres, apellidos, identificacion, correo, telefono,
                contrasena, rol, estado, fecha_creacion
            ) VALUES (
                'Carolina', 'Copacondori', '87654321', 'admin@smartcity.test', '999888777',
                '$2a$10$rMV8WIM200HwMxhFRvSMhuh8RDKJ21V3qmB0V.PDAXbmbXhPgJPJ2',
                'ADMINISTRADOR', 'ACTIVO', NOW()
            )
            RETURNING codigo
        )
        INSERT INTO administradores (codigo_usuario, nivel_acceso)
        SELECT codigo, 1 FROM nuevo;
    END IF;
END $$;

-- Verificación:
-- SELECT u.codigo, u.correo, u.rol, u.estado, a.nivel_acceso
-- FROM usuarios u JOIN administradores a ON a.codigo_usuario = u.codigo
-- WHERE u.correo = 'admin@smartcity.test';
