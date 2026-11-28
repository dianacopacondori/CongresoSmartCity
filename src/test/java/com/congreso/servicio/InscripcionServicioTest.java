package com.congreso.servicio;

import com.congreso.dao.ActividadDAO;
import com.congreso.dao.AsistenteDAO;
import com.congreso.dao.InscripcionDAO;
import com.congreso.dao.PagoDAO;
import com.congreso.modelo.Asistente;
import com.congreso.modelo.Inscripcion;
import com.congreso.modelo.Pago;
import com.congreso.modelo.enums.EstadoInscripcion;
import com.congreso.modelo.enums.EstadoPago;
import com.congreso.modelo.enums.ModalidadPago;
import com.congreso.modelo.enums.RolUsuario;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class InscripcionServicioTest {
    private InscripcionDAO inscripciones;
    private PagoDAO pagos;
    private InscripcionServicio servicio;
    private Asistente asistente;

    @BeforeEach
    void configurar() {
        inscripciones = mock(InscripcionDAO.class);
        AsistenteDAO asistentes = mock(AsistenteDAO.class);
        pagos = mock(PagoDAO.class);
        servicio = new InscripcionServicio(inscripciones, asistentes, mock(ActividadDAO.class), pagos);
        asistente = new Asistente();
        asistente.setCodigo(7L);
        asistente.setRol(RolUsuario.ASISTENTE);
        asistente.setCorreo("activo@example.invalid");
        when(inscripciones.findByAsistente(asistente)).thenReturn(List.of());
        when(inscripciones.saveAndFlush(any())).thenAnswer(invocacion -> invocacion.getArgument(0));
    }

    @Test
    void rechazaTiposDeInscripcionNoAprobados() {
        assertEquals("Tipo de inscripción no válido. Elija Estudiante o Externo.",
                assertThrows(IllegalArgumentException.class,
                        () -> servicio.crearInscripcion(asistente, "Invitado")).getMessage());
        verify(inscripciones, never()).saveAndFlush(any());
    }

    @Test
    void rechazaCrearOtraInscripcionMientrasExistaUnaNoCancelada() {
        Inscripcion existente = new Inscripcion(asistente, "Estudiante");
        when(inscripciones.findByAsistente(asistente)).thenReturn(List.of(existente));

        assertEquals("Ya existe una inscripción no cancelada para este asistente",
                assertThrows(IllegalStateException.class,
                        () -> servicio.crearInscripcion(asistente, "Externo")).getMessage());
        verify(inscripciones, never()).saveAndFlush(any());
    }

    @Test
    void asignaLasTarifasAprobadasYPermiteReinscripcionTrasCancelacion() {
        Inscripcion cancelada = new Inscripcion(asistente, "Estudiante");
        cancelada.setEstado(EstadoInscripcion.CANCELADA);
        when(inscripciones.findByAsistente(asistente)).thenReturn(List.of(cancelada));

        Inscripcion estudiante = servicio.crearInscripcion(asistente, "ESTUDIANTE");
        Inscripcion externo = servicio.crearInscripcion(asistente, "Externo");

        assertEquals("Estudiante", estudiante.getTipo());
        assertEquals(new BigDecimal("50.00"), estudiante.getTarifa());
        assertEquals("Externo", externo.getTipo());
        assertEquals(new BigDecimal("100.00"), externo.getTarifa());
    }

    @Test
    void noPermiteCrearInscripcionParaAsistenteInactivo() {
        asistente.setEstado(com.congreso.modelo.enums.EstadoUsuario.SUSPENDIDO);

        assertThrows(IllegalStateException.class,
                () -> servicio.crearInscripcion(asistente, "Estudiante"));
        verify(inscripciones, never()).saveAndFlush(any());
    }

    @Test
    void resumenDerivaEstadoYSaldosDelPagoAsociado() {
        Inscripcion inscripcion = new Inscripcion(asistente, "Estudiante");
        inscripcion.setCodigo(9L);
        Pago parcial = pago(inscripcion, EstadoPago.PARCIAL, 25.0);
        when(pagos.findByInscripcion(inscripcion)).thenReturn(Optional.of(parcial));

        var resumen = servicio.calcularResumenPago(inscripcion);
        assertEquals(EstadoInscripcion.PENDIENTE, resumen.estado());
        assertEquals(EstadoPago.PARCIAL, resumen.estadoPago());
        assertEquals(new BigDecimal("25.0"), resumen.saldo());

        parcial.setEstado(EstadoPago.PAGADO);
        parcial.setSaldo(0.0);
        resumen = servicio.calcularResumenPago(inscripcion);
        assertEquals(EstadoInscripcion.CONFIRMADA, resumen.estado());
        assertEquals(0, resumen.saldo().compareTo(BigDecimal.ZERO));
    }

    @Test
    void saldoPendienteSinPagoEsLaTarifaYCanceladaConservaSuEstado() {
        Inscripcion inscripcion = new Inscripcion(asistente, "Externo");
        when(pagos.findByInscripcion(inscripcion)).thenReturn(Optional.empty());

        var resumen = servicio.calcularResumenPago(inscripcion);
        assertEquals(EstadoInscripcion.PENDIENTE, resumen.estado());
        assertEquals(new BigDecimal("100.00"), resumen.saldo());

        inscripcion.setEstado(EstadoInscripcion.CANCELADA);
        resumen = servicio.calcularResumenPago(inscripcion);
        assertEquals(EstadoInscripcion.CANCELADA, resumen.estado());
        assertEquals(BigDecimal.ZERO, resumen.saldo());
    }

    @Test
    void rechazaConfirmarSiElPagoNoEstaCompletoYSinCambiarLaInscripcion() {
        Inscripcion inscripcion = new Inscripcion(asistente, "Estudiante");
        inscripcion.setCodigo(11L);
        when(inscripciones.bloquearPorCodigo(11L)).thenReturn(Optional.of(inscripcion));
        when(pagos.findByInscripcion(inscripcion)).thenReturn(Optional.empty());

        assertEquals("No se puede confirmar la inscripción: el pago simulado debe estar completo "
                        + "(estado PAGADO y saldo S/ 0.00).",
                assertThrows(IllegalStateException.class,
                        () -> servicio.confirmarInscripcion(11L)).getMessage());
        assertEquals(EstadoInscripcion.PENDIENTE, inscripcion.getEstado());
        assertFalse(inscripcion.isConfirmacion());
        verify(inscripciones, never()).saveAndFlush(any());
    }

    @Test
    void pagoParcialTampocoPermiteConfirmar() {
        Inscripcion inscripcion = new Inscripcion(asistente, "Estudiante");
        inscripcion.setCodigo(13L);
        when(inscripciones.bloquearPorCodigo(13L)).thenReturn(Optional.of(inscripcion));
        when(pagos.findByInscripcion(inscripcion))
                .thenReturn(Optional.of(pago(inscripcion, EstadoPago.PARCIAL, 25.0)));

        assertThrows(IllegalStateException.class, () -> servicio.confirmarInscripcion(13L));
        assertEquals(EstadoInscripcion.PENDIENTE, inscripcion.getEstado());
        assertFalse(inscripcion.isConfirmacion());
        verify(inscripciones, never()).saveAndFlush(any());
    }

    @Test
    void confirmarPersisteSoloCuandoElPagoEstaPagadoYSinSaldo() {
        Inscripcion inscripcion = new Inscripcion(asistente, "Estudiante");
        inscripcion.setCodigo(12L);
        Pago pago = pago(inscripcion, EstadoPago.PAGADO, 0.0);
        when(inscripciones.bloquearPorCodigo(12L)).thenReturn(Optional.of(inscripcion));
        when(pagos.findByInscripcion(inscripcion)).thenReturn(Optional.of(pago));
        when(inscripciones.saveAndFlush(inscripcion)).thenReturn(inscripcion);

        assertTrue(servicio.confirmarInscripcion(12L));
        assertEquals(EstadoInscripcion.CONFIRMADA, inscripcion.getEstado());
        assertTrue(inscripcion.isConfirmacion());
        verify(inscripciones).saveAndFlush(inscripcion);
    }

    private Pago pago(Inscripcion inscripcion, EstadoPago estado, double saldo) {
        Pago pago = new Pago(asistente, inscripcion.getTarifa().doubleValue(), ModalidadPago.COMPLETO, 1);
        pago.setInscripcion(inscripcion);
        pago.setEstado(estado);
        pago.setSaldo(saldo);
        return pago;
    }
}
