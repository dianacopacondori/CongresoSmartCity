package com.congreso.servicio;

import com.congreso.dao.SalaDAO;
import com.congreso.modelo.Actividad;
import com.congreso.modelo.Ponencia;
import com.congreso.modelo.Sala;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SalaServicioTest {

    private SalaDAO salaDAO;
    private SalaServicio servicio;

    @BeforeEach
    void setUp() {
        salaDAO = mock(SalaDAO.class);
        servicio = new SalaServicio(salaDAO);
    }

    @Test
    void actualizarSalaConservaActividadesYaAsignadas() {
        Sala existente = new Sala("Sala original", 30, "Piso 1");
        existente.setCodigo(2L);
        Actividad actividad = new Ponencia();
        actividad.setCupo(20);
        existente.setActividades(List.of(actividad));
        when(salaDAO.findById(2L)).thenReturn(Optional.of(existente));
        when(salaDAO.saveAndFlush(existente)).thenReturn(existente);

        Sala actualizada = servicio.actualizarSala(2L, new Sala("Sala nueva", 40, "Piso 2"));

        assertEquals("Sala nueva", actualizada.getNombre());
        assertEquals(1, actualizada.getActividades().size());
    }

    @Test
    void eliminarSalaConActividadesSeRechaza() {
        Sala existente = new Sala("Sala original", 30, "Piso 1");
        existente.setActividades(List.of(new Ponencia()));
        when(salaDAO.findById(2L)).thenReturn(Optional.of(existente));

        assertThrows(IllegalArgumentException.class, () -> servicio.eliminarSala(2L));

        verify(salaDAO, never()).delete(existente);
    }

    @Test
    void noPermiteReducirCapacidadPorDebajoDelCupoAsignado() {
        Sala existente = new Sala("Sala", 30, "Piso 1");
        existente.setCodigo(2L);
        Actividad actividad = new Ponencia();
        actividad.setCupo(20);
        existente.setActividades(List.of(actividad));
        when(salaDAO.findById(2L)).thenReturn(Optional.of(existente));

        assertThrows(IllegalArgumentException.class,
                () -> servicio.actualizarSala(2L, new Sala("Sala", 10, "Piso 1")));
        verify(salaDAO, never()).saveAndFlush(existente);
    }
}
