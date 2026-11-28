package com.congreso.servicio;

import com.congreso.dto.ActividadFormulario;
import com.congreso.modelo.Colaborador;
import com.congreso.modelo.Sala;
import com.congreso.modelo.Taller;
import com.congreso.modelo.enums.RolUsuario;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.transaction.annotation.Transactional;

import javax.sql.DataSource;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Ejecutar explícitamente con -Dtest=ActividadSalaPostgresIT. Datos ficticios y rollback. */
@SpringBootTest
@ActiveProfiles({"dev", "local"})
@TestPropertySource(properties = {
        "spring.jpa.hibernate.ddl-auto=validate", "spring.jpa.show-sql=false", "spring.sql.init.mode=never"
})
@Transactional
class ActividadSalaPostgresIT {
    @Autowired private ActividadServicio actividadServicio;
    @Autowired private EntityManager em;
    @Autowired private DataSource dataSource;

    @Test
    void persisteCostoTallerYRechazaCruceDeSala() throws SQLException {
        try (var conexion = dataSource.getConnection()) {
            assertEquals("PostgreSQL", conexion.getMetaData().getDatabaseProductName());
        }

        Sala sala = new Sala("Sala prueba " + UUID.randomUUID(), 30, "Piso test");
        em.persist(sala);
        Colaborador instructor = instructor();
        em.persist(instructor);
        em.flush();

        ActividadFormulario primero = formulario(sala.getCodigo(), instructor.getCodigo(), "09:00", "10:00");
        Taller taller = (Taller) actividadServicio.crearDesdeFormulario(primero);
        em.flush();
        Long tallerId = taller.getCodigo();
        em.clear();

        assertEquals(new BigDecimal("25.50"), em.find(Taller.class, tallerId).getCosto());

        ActividadFormulario superpuesto = formulario(sala.getCodigo(), instructor.getCodigo(), "09:30", "10:30");
        assertThrows(IllegalArgumentException.class,
                () -> actividadServicio.crearDesdeFormulario(superpuesto));
    }

    private Colaborador instructor() {
        String id = UUID.randomUUID().toString().replace("-", "").substring(0, 18);
        return new Colaborador("Prueba", "Instructor", id,
                "instructor-" + id + "@example.invalid", "0000000000",
                "hash-de-prueba-no-real", "Instituto de prueba", RolUsuario.INSTRUCTOR);
    }

    private ActividadFormulario formulario(Long salaId, Long instructorId, String inicio, String fin) {
        ActividadFormulario form = new ActividadFormulario();
        form.setTipo("TALLER");
        form.setTitulo("Taller de prueba " + UUID.randomUUID());
        form.setFecha(LocalDate.of(2027, 1, 15));
        form.setHorarioInicio(LocalTime.parse(inicio));
        form.setHorarioFin(LocalTime.parse(fin));
        form.setCupo(20);
        form.setSalaId(salaId);
        form.setResponsableId(instructorId);
        form.setCosto(new BigDecimal("25.50"));
        return form;
    }
}
