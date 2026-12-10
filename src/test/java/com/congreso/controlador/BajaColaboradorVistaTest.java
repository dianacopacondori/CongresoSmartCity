package com.congreso.controlador;

import com.congreso.dao.UsuarioDAO;
import com.congreso.seguridad.ConfiguracionSeguridad;
import com.congreso.servicio.ColaboradorServicio;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** La baja de colaboradores es POST + CSRF y siempre lógica. */
@WebMvcTest(AdminColaboradorController.class)
@Import(ConfiguracionSeguridad.class)
class BajaColaboradorVistaTest {

    private static final String ADMIN = "admin@example.invalid";

    @Autowired private MockMvc mvc;
    @MockBean private ColaboradorServicio colaboradorServicio;
    @MockBean private UsuarioDAO usuarioDAO;

    @Test
    @WithMockUser(username = ADMIN, roles = "ADMINISTRADOR")
    void bajaConPostYCsrfLlamaAlServicioConElAdministrador() throws Exception {
        mvc.perform(post("/admin/colaboradores/eliminar/4").with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/colaboradores"))
                .andExpect(flash().attributeExists("mensaje"));

        verify(colaboradorServicio).darDeBaja(4L, ADMIN);
    }

    @Test
    @WithMockUser(username = ADMIN, roles = "ADMINISTRADOR")
    void reactivarConPostYCsrfLlamaAlServicio() throws Exception {
        mvc.perform(post("/admin/colaboradores/reactivar/4").with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/colaboradores"))
                .andExpect(flash().attributeExists("mensaje"));

        verify(colaboradorServicio).reactivar(4L, ADMIN);
    }

    @Test
    @WithMockUser(username = ADMIN, roles = "ADMINISTRADOR")
    void reactivarRequiereCsrf() throws Exception {
        mvc.perform(post("/admin/colaboradores/reactivar/4"))
                .andExpect(status().isForbidden());

        verify(colaboradorServicio, never()).reactivar(org.mockito.ArgumentMatchers.anyLong(),
                org.mockito.ArgumentMatchers.anyString());
    }

    @Test
    @WithMockUser(username = ADMIN, roles = "ADMINISTRADOR")
    void bajaPorGetNoEstaPermitida() throws Exception {
        mvc.perform(get("/admin/colaboradores/eliminar/4"))
                .andExpect(status().isMethodNotAllowed());

        verify(colaboradorServicio, never()).darDeBaja(org.mockito.ArgumentMatchers.anyLong(),
                org.mockito.ArgumentMatchers.anyString());
    }

    @Test
    @WithMockUser(username = ADMIN, roles = "ADMINISTRADOR")
    void bajaSinCsrfEsRechazada() throws Exception {
        mvc.perform(post("/admin/colaboradores/eliminar/4"))
                .andExpect(status().isForbidden());

        verify(colaboradorServicio, never()).darDeBaja(org.mockito.ArgumentMatchers.anyLong(),
                org.mockito.ArgumentMatchers.anyString());
    }
}
