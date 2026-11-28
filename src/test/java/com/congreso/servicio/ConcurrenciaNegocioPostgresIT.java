package com.congreso.servicio;

import com.congreso.modelo.*;
import com.congreso.modelo.enums.*;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.transaction.support.TransactionTemplate;

import javax.sql.DataSource;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** La fixture se confirma antes de competir; cada intento usa una transacción independiente. */
@SpringBootTest
@ActiveProfiles({"dev", "local"})
@TestPropertySource(properties = {
        "spring.jpa.hibernate.ddl-auto=validate",
        "spring.jpa.show-sql=false",
        "spring.sql.init.mode=never"
})
class ConcurrenciaNegocioPostgresIT {

    @Autowired private AsistenciaServicio asistenciaServicio;
    @Autowired private EntityManager em;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private TransactionTemplate transacciones;
    @Autowired private DataSource dataSource;

    @Test
    void dosCheckInsSimultaneosDelMismoAsistenteDejanUnaSolaAsistencia() throws Exception {
        try (var connection = dataSource.getConnection()) {
            assertEquals("PostgreSQL", connection.getMetaData().getDatabaseProductName());
        }

        Datos datos = transacciones.execute(status -> crearDatos());
        try {
            CountDownLatch inicio = new CountDownLatch(1);
            var ejecutor = Executors.newFixedThreadPool(2);
            try {
                var primera = ejecutor.submit(() -> intentar(inicio, datos));
                var segunda = ejecutor.submit(() -> intentar(inicio, datos));
                inicio.countDown();
                assertTrue(primera.get(20, TimeUnit.SECONDS) ^ segunda.get(20, TimeUnit.SECONDS),
                        "Solo una operación concurrente debe registrar el check-in");
            } finally {
                ejecutor.shutdownNow();
                ejecutor.awaitTermination(5, TimeUnit.SECONDS);
            }

            assertEquals(1L, jdbc.queryForObject(
                    "SELECT COUNT(*) FROM asistencias WHERE codigo_asistente = ? AND codigo_actividad = ?",
                    Long.class, datos.asistente(), datos.actividad()));
        } finally {
            transacciones.executeWithoutResult(status -> limpiar(datos));
        }
    }

    private boolean intentar(CountDownLatch inicio, Datos datos) throws InterruptedException {
        inicio.await();
        try {
            asistenciaServicio.registrarAsistencia(datos.asistente(), datos.actividad(),
                    "MANUAL", null, datos.correoAdmin());
            return true;
        } catch (IllegalStateException e) {
            return false;
        }
    }

    private Datos crearDatos() {
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 14);

        Asistente asistente = new Asistente();
        asistente.setNombres("Asistente");
        asistente.setApellidos("Concurrencia M13");
        asistente.setIdentificacion("C" + suffix);
        asistente.setCorreo("m13-asistencia-" + suffix + "@example.invalid");
        asistente.setContrasena("hash-de-prueba-no-real");
        asistente.setRol(RolUsuario.ASISTENTE);
        em.persist(asistente);

        Administrador admin = new Administrador();
        admin.setNombres("Admin");
        admin.setApellidos("Concurrencia M13");
        admin.setIdentificacion("A" + suffix);
        admin.setCorreo("m13-admin-checkin-" + suffix + "@example.invalid");
        admin.setContrasena("hash-de-prueba-no-real");
        admin.setRol(RolUsuario.ADMINISTRADOR);
        admin.setNivelAcceso(1);
        em.persist(admin);

        Colaborador ponente = new Colaborador();
        ponente.setNombres("Ponente");
        ponente.setApellidos("Concurrencia M13");
        ponente.setIdentificacion("P" + suffix);
        ponente.setCorreo("m13-ponente-checkin-" + suffix + "@example.invalid");
        ponente.setContrasena("hash-de-prueba-no-real");
        ponente.setRol(RolUsuario.PONENTE);
        ponente.setTipoColaborador(RolUsuario.PONENTE);
        em.persist(ponente);

        Sala sala = new Sala("Sala check-in " + suffix, 10, "Pruebas M13");
        em.persist(sala);
        Ponencia actividad = new Ponencia();
        actividad.setTitulo("Actividad check-in " + suffix);
        actividad.setSala(sala);
        actividad.setPonente(ponente);
        actividad.setFecha(LocalDate.now().plusDays(1));
        actividad.setHorarioInicio(LocalTime.of(9, 0));
        actividad.setHorarioFin(LocalTime.of(10, 0));
        actividad.setCupo(10);
        em.persist(actividad);
        em.flush();

        Inscripcion inscripcion = new Inscripcion(asistente, "Estudiante");
        inscripcion.confirmar();
        inscripcion.agregarActividad(actividad);
        em.persist(inscripcion);
        Pago pago = new Pago(asistente, 50, ModalidadPago.COMPLETO, 1);
        pago.setInscripcion(inscripcion);
        pago.setEstado(EstadoPago.PAGADO);
        pago.setSaldo(0);
        em.persist(pago);
        em.flush();

        return new Datos(asistente.getCodigo(), admin.getCorreo(), inscripcion.getCodigo(),
                actividad.getCodigo(), sala.getCodigo(), ponente.getCodigo(), admin.getCodigo());
    }

    private void limpiar(Datos datos) {
        jdbc.update("DELETE FROM asistencias WHERE codigo_asistente = ? AND codigo_actividad = ?",
                datos.asistente(), datos.actividad());
        jdbc.update("DELETE FROM detalle_inscripcion WHERE codigo_inscripcion = ?", datos.inscripcion());
        jdbc.update("DELETE FROM pagos WHERE codigo_inscripcion = ?", datos.inscripcion());
        jdbc.update("DELETE FROM inscripciones WHERE codigo = ?", datos.inscripcion());
        jdbc.update("DELETE FROM ponencias WHERE codigo_actividad = ?", datos.actividad());
        jdbc.update("DELETE FROM actividades WHERE codigo = ?", datos.actividad());
        jdbc.update("DELETE FROM salas WHERE codigo = ?", datos.sala());
        jdbc.update("DELETE FROM colaboradores WHERE codigo_usuario = ?", datos.ponente());
        jdbc.update("DELETE FROM asistentes WHERE codigo_usuario = ?", datos.asistente());
        jdbc.update("DELETE FROM administradores WHERE codigo_usuario = ?", datos.admin());
        jdbc.update("DELETE FROM usuarios WHERE codigo IN (?, ?, ?)",
                datos.asistente(), datos.ponente(), datos.admin());
    }

    private record Datos(Long asistente, String correoAdmin, Long inscripcion,
                         Long actividad, Long sala, Long ponente, Long admin) {}
}
