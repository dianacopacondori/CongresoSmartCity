package com.congreso.servicio;

import com.congreso.dao.NotificacionDAO;
import com.congreso.dao.NotificacionEnviadaDAO;
import com.congreso.interfaces.Notificador;
import com.congreso.modelo.Asistente;
import com.congreso.modelo.Notificacion;
import com.congreso.modelo.ResultadoNotificacion;
import com.congreso.modelo.enums.EstadoNotificacion;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class NotificacionServicioTest {
    private NotificacionDAO notificacionDAO;
    private NotificacionEnviadaDAO registroDAO;
    private Notificador notificador;
    private NotificacionServicio servicio;
    private Asistente asistente;

    @BeforeEach
    void setUp() {
        notificacionDAO = mock(NotificacionDAO.class);
        registroDAO = mock(NotificacionEnviadaDAO.class);
        notificador = mock(Notificador.class);
        servicio = new NotificacionServicio(notificacionDAO, registroDAO, notificador);
        asistente = new Asistente();
        asistente.setCorreo("ana@example.invalid");
        when(notificacionDAO.save(any(Notificacion.class))).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void mockNuncaSeReportaComoEnviado() {
        when(notificador.enviar(anyString(), anyString(), anyString()))
                .thenReturn(new ResultadoNotificacion(EstadoNotificacion.SIMULADO, LocalDateTime.now()));

        Notificacion guardada = servicio.enviarSolicitudInscripcion(asistente);

        assertEquals(EstadoNotificacion.SIMULADO, guardada.getEstadoEnvio());
        verify(notificacionDAO, atLeastOnce()).save(any(Notificacion.class));
        verify(registroDAO).save(any());
    }

    @Test
    void falloSmtpSePersisteSinLanzarError() {
        when(notificador.enviar(anyString(), anyString(), anyString()))
                .thenReturn(new ResultadoNotificacion(EstadoNotificacion.FALLIDO, LocalDateTime.now()));

        Notificacion guardada = servicio.enviarConfirmacionInscripcion(
                asistente, "Confirmada", "Pago completo");

        assertEquals(EstadoNotificacion.FALLIDO, guardada.getEstadoEnvio());
        verify(registroDAO).save(any());
    }

    @Test
    void excepcionDelNotificadorSeConvierteEnFallido() {
        when(notificador.enviar(anyString(), anyString(), anyString()))
                .thenThrow(new RuntimeException("SMTP"));

        Notificacion guardada = servicio.enviarAgendaPersonalizada(asistente, "Actividad");

        assertEquals(EstadoNotificacion.FALLIDO, guardada.getEstadoEnvio());
        verify(registroDAO).save(any());
    }
}
