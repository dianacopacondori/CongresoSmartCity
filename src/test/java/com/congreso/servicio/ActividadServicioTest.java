package com.congreso.servicio;

import com.congreso.dao.ActividadDAO;
import com.congreso.dao.ColaboradorDAO;
import com.congreso.dao.SalaDAO;
import com.congreso.dto.ActividadFormulario;
import com.congreso.modelo.Actividad;
import com.congreso.modelo.Colaborador;
import com.congreso.modelo.Ponencia;
import com.congreso.modelo.Sala;
import com.congreso.modelo.Taller;
import com.congreso.modelo.enums.EstadoActividad;
import com.congreso.modelo.enums.EstadoUsuario;
import com.congreso.modelo.enums.RolUsuario;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.LocalDate;
import java.time.LocalTime;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ActividadServicioTest {

    private ActividadDAO actividadDAO;
    private SalaDAO salaDAO;
    private ColaboradorDAO colaboradorDAO;
    private ActividadServicio servicio;

    @BeforeEach
    void setUp() {
        actividadDAO = mock(ActividadDAO.class);
        salaDAO = mock(SalaDAO.class);
        colaboradorDAO = mock(ColaboradorDAO.class);
        servicio = new ActividadServicio(actividadDAO, salaDAO, colaboradorDAO);
    }

    @Test
    void creaPonenciaConSalaYResponsableValidos() {
        ActividadFormulario form = formulario();
        Sala sala = new Sala("Sala A", 30, "Piso 1");
        Colaborador ponente = new Colaborador();
        ponente.setTipoColaborador(RolUsuario.PONENTE);
        when(salaDAO.bloquearPorCodigo(1L)).thenReturn(Optional.of(sala));
        when(actividadDAO.findBySalaAndFecha(sala, form.getFecha())).thenReturn(List.of());
        when(colaboradorDAO.findById(2L)).thenReturn(Optional.of(ponente));

        servicio.crearDesdeFormulario(form);

        ArgumentCaptor<Actividad> captor = ArgumentCaptor.forClass(Actividad.class);
        verify(actividadDAO).save(captor.capture());
        Ponencia actividad = assertInstanceOf(Ponencia.class, captor.getValue());
        assertEquals("Ciudad inteligente", actividad.getTitulo());
        assertEquals(sala, actividad.getSala());
        assertEquals(ponente, actividad.getPonente());
    }

    @Test
    void rechazaCupoMayorQueLaCapacidad() {
        ActividadFormulario form = formulario();
        when(salaDAO.bloquearPorCodigo(1L)).thenReturn(Optional.of(new Sala("Sala A", 10, "Piso 1")));

        assertThrows(IllegalArgumentException.class, () -> servicio.crearDesdeFormulario(form));
        verify(actividadDAO, never()).save(any());
    }

    @Test
    void creaTallerConCostoInformativoNoNegativo() {
        ActividadFormulario form = formulario();
        form.setTipo("TALLER");
        form.setCosto(new BigDecimal("25.50"));
        Sala sala = new Sala("Sala A", 30, "Piso 1");
        Colaborador instructor = new Colaborador();
        instructor.setTipoColaborador(RolUsuario.INSTRUCTOR);
        when(salaDAO.bloquearPorCodigo(1L)).thenReturn(Optional.of(sala));
        when(actividadDAO.findBySalaAndFecha(sala, form.getFecha())).thenReturn(List.of());
        when(colaboradorDAO.findById(2L)).thenReturn(Optional.of(instructor));

        servicio.crearDesdeFormulario(form);

        ArgumentCaptor<Actividad> captor = ArgumentCaptor.forClass(Actividad.class);
        verify(actividadDAO).save(captor.capture());
        assertEquals(new BigDecimal("25.50"), assertInstanceOf(Taller.class, captor.getValue()).getCosto());
    }

    @Test
    void rechazaResponsableDeTipoIncorrectoYCostoNegativo() {
        ActividadFormulario ponencia = formulario();
        Colaborador instructor = new Colaborador();
        instructor.setTipoColaborador(RolUsuario.INSTRUCTOR);
        Sala sala = new Sala("Sala A", 30, "Piso 1");
        when(salaDAO.bloquearPorCodigo(1L)).thenReturn(Optional.of(sala));
        when(actividadDAO.findBySalaAndFecha(sala, ponencia.getFecha())).thenReturn(List.of());
        when(colaboradorDAO.findById(2L)).thenReturn(Optional.of(instructor));
        assertThrows(IllegalArgumentException.class, () -> servicio.crearDesdeFormulario(ponencia));
        verify(actividadDAO, never()).save(any());

        ActividadFormulario taller = formulario();
        taller.setTipo("TALLER");
        taller.setCosto(new BigDecimal("-0.01"));
        assertThrows(IllegalArgumentException.class, () -> servicio.crearDesdeFormulario(taller));
        verify(salaDAO, times(1)).bloquearPorCodigo(1L);
    }

    @Test
    void rechazaAsignarResponsableInactivo() {
        ActividadFormulario form = formulario();
        Sala sala = new Sala("Sala A", 30, "Piso 1");
        Colaborador ponente = new Colaborador();
        ponente.setTipoColaborador(RolUsuario.PONENTE);
        ponente.setEstado(EstadoUsuario.SUSPENDIDO);
        when(salaDAO.bloquearPorCodigo(1L)).thenReturn(Optional.of(sala));
        when(actividadDAO.findBySalaAndFecha(sala, form.getFecha())).thenReturn(List.of());
        when(colaboradorDAO.findById(2L)).thenReturn(Optional.of(ponente));

        assertThrows(IllegalArgumentException.class, () -> servicio.crearDesdeFormulario(form));

        verify(actividadDAO, never()).save(any());
    }

    @Test
    void costoNoPuedeAplicarseAUnaPonencia() {
        ActividadFormulario form = formulario();
        form.setCosto(new BigDecimal("10.00"));

        assertThrows(IllegalArgumentException.class, () -> servicio.crearDesdeFormulario(form));

        verify(salaDAO, never()).bloquearPorCodigo(any());
        verify(actividadDAO, never()).save(any());
    }

    @Test
    void rechazaCruceDeHorarioEnSala() {
        ActividadFormulario form = formulario();
        Sala sala = new Sala("Sala A", 30, "Piso 1");
        Ponencia existente = new Ponencia();
        existente.setCodigo(9L);
        existente.setEstado(EstadoActividad.ACTIVA);
        existente.setHorarioInicio(LocalTime.of(9, 30));
        existente.setHorarioFin(LocalTime.of(10, 30));
        when(salaDAO.bloquearPorCodigo(1L)).thenReturn(Optional.of(sala));
        when(actividadDAO.findBySalaAndFecha(sala, form.getFecha())).thenReturn(List.of(existente));

        assertThrows(IllegalArgumentException.class, () -> servicio.crearDesdeFormulario(form));

        verify(actividadDAO, never()).save(any());
    }

    @Test
    void cancelarActividadConInscritosSigueRechazado() {
        Ponencia actividad = new Ponencia();
        actividad.setCodigo(12L);
        actividad.setInscritos(1);
        when(actividadDAO.bloquearCodigo(12L)).thenReturn(Optional.of(12L));
        when(actividadDAO.findById(12L)).thenReturn(Optional.of(actividad));

        assertThrows(IllegalArgumentException.class, () -> servicio.cancelarActividad(12L));

        verify(actividadDAO, never()).save(any());
    }

    private ActividadFormulario formulario() {
        ActividadFormulario form = new ActividadFormulario();
        form.setTipo("PONENCIA");
        form.setTitulo("Ciudad inteligente");
        form.setFecha(LocalDate.of(2026, 11, 20));
        form.setHorarioInicio(LocalTime.of(9, 0));
        form.setHorarioFin(LocalTime.of(10, 0));
        form.setCupo(20);
        form.setSalaId(1L);
        form.setResponsableId(2L);
        return form;
    }
}
