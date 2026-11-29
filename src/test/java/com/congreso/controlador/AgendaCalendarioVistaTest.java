package com.congreso.controlador;

import com.congreso.dao.AsistenteDAO;
import com.congreso.dao.UsuarioDAO;
import com.congreso.modelo.Asistente;
import com.congreso.modelo.Ponencia;
import com.congreso.modelo.Sala;
import com.congreso.modelo.enums.RolUsuario;
import com.congreso.seguridad.ConfiguracionSeguridad;
import com.congreso.servicio.InscripcionServicio;
import com.congreso.servicio.PagoServicio;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(InscripcionServlet.class)
@Import({ConfiguracionSeguridad.class, AgendaCalendarioVistaTest.ControladorAnterior.class})
class AgendaCalendarioVistaTest {
    @Autowired private MockMvc mvc;
    @MockBean private UsuarioDAO usuarios;
    @MockBean private AsistenteDAO asistentes;
    @MockBean private InscripcionServicio inscripciones;
    @MockBean private PagoServicio pagos;

    @BeforeEach
    void preparar() {
        Asistente propia = new Asistente();
        propia.setCodigo(7L);
        propia.setRol(RolUsuario.ASISTENTE);
        when(asistentes.findByCorreo("ana@example.invalid")).thenReturn(Optional.of(propia));
        when(inscripciones.obtenerAgendaPersonalizada(7L)).thenReturn(List.of(
                actividad("Ponencia de Ana", 9), actividad("Taller de Ana", 11)));
    }

    @Test
    @WithMockUser(username = "ana@example.invalid", roles = "ASISTENTE")
    void cambiaEntreListaYCalendarioSinPerderActividades() throws Exception {
        mvc.perform(get("/inscripciones/mi-agenda"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Ponencia de Ana")))
                .andExpect(content().string(containsString("Taller de Ana")))
                .andExpect(content().string(containsString("vista=calendario&amp;mes=2026-11")));
        mvc.perform(get("/inscripciones/mi-agenda").param("vista", "calendario").param("mes", "2026-11"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Calendario mensual")))
                .andExpect(content().string(containsString("Ponencia de Ana")))
                .andExpect(content().string(containsString("Taller de Ana")))
                .andExpect(content().string(containsString("Sala A")));
    }

    @Test
    @WithMockUser(roles = "ASISTENTE")
    void plantillaNoFallaSiServidorTodaviaUsaModeloAnterior() throws Exception {
        mvc.perform(get("/prueba-agenda-modelo-anterior"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Actividad del modelo anterior")))
                .andExpect(content().string(containsString("Mi agenda")));
    }

    @Test
    @WithMockUser(username = "ana@example.invalid", roles = "ASISTENTE")
    void otroMesNoMuestraEventosYSePuedeRegresar() throws Exception {
        mvc.perform(get("/inscripciones/mi-agenda").param("vista", "calendario").param("mes", "2026-12"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("No tienes actividades inscritas en este mes")))
                .andExpect(content().string(not(containsString("Ponencia de Ana"))))
                .andExpect(content().string(containsString("mes=2026-11")));
    }

    @Test
    @WithMockUser(username = "ana@example.invalid", roles = "ASISTENTE")
    void mesInvalidoNoRompeLaVista() throws Exception {
        mvc.perform(get("/inscripciones/mi-agenda").param("vista", "calendario")
                        .param("mes", "2026-99"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Ponencia de Ana")));
    }

    @Test
    @WithMockUser(roles = "ADMINISTRADOR")
    void administradorNoPuedeVerAgendaAjena() throws Exception {
        mvc.perform(get("/inscripciones/mi-agenda")).andExpect(status().isForbidden());
        verify(inscripciones, never()).obtenerAgendaPersonalizada(anyLong());
    }

    private Ponencia actividad(String titulo, int hora) {
        Ponencia actividad = new Ponencia();
        actividad.setTitulo(titulo);
        actividad.setFecha(LocalDate.of(2026, 11, 28));
        actividad.setHorarioInicio(LocalTime.of(hora, 0));
        actividad.setHorarioFin(LocalTime.of(hora + 1, 0));
        actividad.setSala(new Sala("Sala A", 30, "Piso 2"));
        return actividad;
    }

    @Controller
    static class ControladorAnterior {
        @GetMapping("/prueba-agenda-modelo-anterior")
        String agendaSinCamposCalendario(Model model) {
            Ponencia actividad = new Ponencia();
            actividad.setTitulo("Actividad del modelo anterior");
            actividad.setFecha(LocalDate.of(2026, 11, 28));
            actividad.setHorarioInicio(LocalTime.of(9, 0));
            actividad.setHorarioFin(LocalTime.of(10, 0));
            model.addAttribute("actividades", List.of(actividad));
            return "agenda-personalizada";
        }
    }
}
