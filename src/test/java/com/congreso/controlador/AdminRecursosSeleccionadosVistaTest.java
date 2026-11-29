package com.congreso.controlador;

import com.congreso.dao.UsuarioDAO;
import com.congreso.modelo.Colaborador;
import com.congreso.modelo.enums.RolUsuario;
import com.congreso.seguridad.ConfiguracionSeguridad;
import com.congreso.servicio.ColaboradorServicio;
import com.congreso.servicio.SalaServicio;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest({AdminColaboradorController.class, AdminSalaController.class})
@Import(ConfiguracionSeguridad.class)
class AdminRecursosSeleccionadosVistaTest {
    @Autowired private MockMvc mvc;
    @MockBean private UsuarioDAO usuarios;
    @MockBean private ColaboradorServicio colaboradores;
    @MockBean private SalaServicio salas;

    @Test
    @WithMockUser(roles = "ASISTENTE")
    void asistenteNoAccedeALosRecursosAdministrativos() throws Exception {
        mvc.perform(get("/admin/salas")).andExpect(status().isForbidden());
        mvc.perform(get("/admin/colaboradores")).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ADMINISTRADOR")
    void formularioDeSalasValidaYNoPersisteSinCsrf() throws Exception {
        when(salas.buscarSalas(null)).thenReturn(List.of());
        mvc.perform(get("/admin/salas")).andExpect(status().isOk())
                .andExpect(content().string(containsString("Nueva sala")));
        mvc.perform(post("/admin/salas").param("nombre", "Sala A").param("capacidad", "20"))
                .andExpect(status().isForbidden());
        mvc.perform(post("/admin/salas").with(csrf()).param("nombre", "Sala A").param("capacidad", "0"))
                .andExpect(status().isOk()).andExpect(model().attributeHasFieldErrors("form", "capacidad"));
        verify(salas, never()).crearSala(any());
    }

    @Test
    @WithMockUser(roles = "ADMINISTRADOR")
    void registroDeColaboradorUsaRolPermitidoYHash() throws Exception {
        mvc.perform(post("/admin/colaboradores").with(csrf())
                        .param("nombres", "Ana").param("apellidos", "Ramos")
                        .param("identificacion", "123").param("correo", "ana@example.invalid")
                        .param("tipoColaborador", "PONENTE").param("contrasena", "clave-segura")
                        .param("rol", "ADMINISTRADOR").param("codigo", "99"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/colaboradores"));
        verify(colaboradores).registrarColaborador(org.mockito.ArgumentMatchers.argThat((Colaborador c) ->
                c.getRol() == RolUsuario.PONENTE && c.getCodigo() == null
                        && c.getContrasena().startsWith("$2")));
    }

    @Test
    @WithMockUser(roles = "ADMINISTRADOR")
    void contrasenaCortaAlEditarSeRechaza() throws Exception {
        mvc.perform(post("/admin/colaboradores/editar/3").with(csrf())
                        .param("nombres", "Ana").param("apellidos", "Ramos")
                        .param("identificacion", "123").param("correo", "ana@example.invalid")
                        .param("tipoColaborador", "PONENTE").param("contrasena", "corta"))
                .andExpect(status().isOk()).andExpect(model().attributeHasFieldErrors("form", "contrasena"));
        verify(colaboradores, never()).actualizarColaborador(any(), any());
    }
}
