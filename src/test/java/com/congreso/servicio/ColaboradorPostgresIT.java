package com.congreso.servicio;

import com.congreso.modelo.Colaborador;
import com.congreso.modelo.enums.RolUsuario;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.transaction.annotation.Transactional;

import javax.sql.DataSource;
import java.sql.SQLException;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Requiere PostgreSQL con V8 aplicada. La transacción deja los datos de prueba sin cambios. */
@SpringBootTest
@ActiveProfiles({"dev", "local"})
@TestPropertySource(properties = {
        "spring.jpa.hibernate.ddl-auto=validate", "spring.jpa.show-sql=false", "spring.sql.init.mode=never"
})
@Transactional
class ColaboradorPostgresIT {

    @Autowired private EntityManager em;
    @Autowired private DataSource dataSource;

    @Test
    void persisteEmpresaEnLaColumnaVersionadaDePostgresql() throws SQLException {
        try (var conexion = dataSource.getConnection()) {
            assertEquals("PostgreSQL", conexion.getMetaData().getDatabaseProductName());
        }

        String id = UUID.randomUUID().toString().replace("-", "").substring(0, 18);
        Colaborador colaborador = new Colaborador("Prueba", "Empresa", id,
                "empresa-" + id + "@example.invalid", "0000000000",
                "hash-de-prueba-no-real", "Instituto de prueba", RolUsuario.COLABORADOR);
        colaborador.setEmpresa("Empresa de prueba");
        em.persist(colaborador);
        em.flush();
        Long codigo = colaborador.getCodigo();
        em.clear();

        assertEquals("Empresa de prueba", em.find(Colaborador.class, codigo).getEmpresa());
    }
}
