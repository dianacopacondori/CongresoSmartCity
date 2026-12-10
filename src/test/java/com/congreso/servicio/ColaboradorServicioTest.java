package com.congreso.servicio;

import com.congreso.dao.ColaboradorDAO;
import com.congreso.dao.UsuarioDAO;
import com.congreso.modelo.Colaborador;
import com.congreso.modelo.Ponencia;
import com.congreso.modelo.Taller;
import com.congreso.modelo.enums.EstadoUsuario;
import com.congreso.modelo.enums.RolUsuario;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ColaboradorServicioTest {

    private ColaboradorDAO colaboradorDAO;
    private UsuarioDAO usuarioDAO;
    private ColaboradorServicio servicio;

    @BeforeEach
    void setUp() {
        colaboradorDAO = mock(ColaboradorDAO.class);
        usuarioDAO = mock(UsuarioDAO.class);
        servicio = new ColaboradorServicio(colaboradorDAO, usuarioDAO);
    }

    @Test
    void bajaLogicaConservaPonenciasYNoBorraLaEntidad() {
        Colaborador colaborador = colaborador();
        Ponencia ponencia = new Ponencia();
        ponencia.setPonente(colaborador);
        colaborador.setPonencias(List.of(ponencia));
        when(colaboradorDAO.findById(4L)).thenReturn(Optional.of(colaborador));
        when(colaboradorDAO.saveAndFlush(colaborador)).thenReturn(colaborador);

        Colaborador resultado = servicio.darDeBaja(4L);

        assertEquals(EstadoUsuario.ELIMINADO, resultado.getEstado());
        assertEquals(1, resultado.getPonencias().size());
        verify(colaboradorDAO, never()).delete(any(Colaborador.class));
    }

    @Test
    void bajaConPonenciasYTalleresConservaTodasLasActividades() {
        Colaborador colaborador = colaborador();
        Ponencia ponencia = new Ponencia();
        ponencia.setPonente(colaborador);
        Taller taller = new Taller();
        taller.setInstructor(colaborador);
        colaborador.setPonencias(List.of(ponencia));
        colaborador.setTalleres(List.of(taller));
        when(colaboradorDAO.findById(5L)).thenReturn(Optional.of(colaborador));
        when(colaboradorDAO.saveAndFlush(colaborador)).thenReturn(colaborador);

        Colaborador resultado = servicio.darDeBaja(5L, "admin@example.invalid");

        assertEquals(EstadoUsuario.ELIMINADO, resultado.getEstado());
        assertEquals(1, resultado.getPonencias().size());
        assertEquals(1, resultado.getTalleres().size());
        verify(colaboradorDAO, never()).delete(any(Colaborador.class));
    }

    @Test
    void reactivarColaboradorSuspendidoConservaActividades() {
        Colaborador colaborador = colaborador();
        colaborador.setEstado(EstadoUsuario.SUSPENDIDO);
        Ponencia ponencia = new Ponencia();
        ponencia.setPonente(colaborador);
        colaborador.setPonencias(List.of(ponencia));
        when(colaboradorDAO.findById(6L)).thenReturn(Optional.of(colaborador));
        when(colaboradorDAO.saveAndFlush(colaborador)).thenReturn(colaborador);

        Colaborador resultado = servicio.reactivar(6L, "admin@example.invalid");

        assertEquals(EstadoUsuario.ACTIVO, resultado.getEstado());
        assertEquals(1, resultado.getPonencias().size());
        verify(colaboradorDAO, never()).delete(any(Colaborador.class));
    }

    @Test
    void noPermiteCambiarTipoSiConservaActividadesAsignadas() {
        Colaborador existente = colaborador();
        Ponencia ponencia = new Ponencia();
        ponencia.setPonente(existente);
        existente.setPonencias(List.of(ponencia));
        Colaborador datos = new Colaborador();
        datos.setCodigo(4L);
        datos.setCorreo("nuevo@example.invalid");
        datos.setIdentificacion("nueva-id");
        datos.setTipoColaborador(RolUsuario.INSTRUCTOR);
        datos.setRol(RolUsuario.INSTRUCTOR);
        when(colaboradorDAO.findById(4L)).thenReturn(Optional.of(existente));

        assertThrows(IllegalArgumentException.class, () -> servicio.actualizarColaborador(4L, datos));

        verify(colaboradorDAO, never()).saveAndFlush(any(Colaborador.class));
    }

    @Test
    void busquedaIncluyeInstitucionYCodigo() {
        Colaborador colaborador = colaborador();
        colaborador.setCodigo(4L);
        colaborador.setInstitucion("Universidad del Norte");
        when(colaboradorDAO.findAll()).thenReturn(List.of(colaborador));

        assertEquals(List.of(colaborador),
                servicio.buscarColaboradores("universidad", null, EstadoUsuario.ACTIVO));
        assertEquals(List.of(colaborador),
                servicio.buscarColaboradores("4", null, EstadoUsuario.ACTIVO));
    }

    private Colaborador colaborador() {
        Colaborador colaborador = new Colaborador();
        colaborador.setCodigo(4L);
        colaborador.setCorreo("ana@example.invalid");
        colaborador.setIdentificacion("id-ana");
        colaborador.setRol(RolUsuario.PONENTE);
        colaborador.setTipoColaborador(RolUsuario.PONENTE);
        colaborador.setEstado(EstadoUsuario.ACTIVO);
        return colaborador;
    }
}
