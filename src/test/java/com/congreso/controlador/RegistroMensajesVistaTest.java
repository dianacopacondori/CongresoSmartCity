package com.congreso.controlador;

import com.congreso.dao.UsuarioDAO;
import com.congreso.seguridad.ConfiguracionSeguridad;
import com.congreso.servicio.DatoRegistroInvalidoException;
import com.congreso.servicio.UsuarioServicio;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Verifica que la plantilla de registro renderiza un mensaje por cada error. */
@WebMvcTest(UsuarioServlet.class)
@Import(ConfiguracionSeguridad.class)
class RegistroMensajesVistaTest {

    @Autowired
    private MockMvc mvc;
    @MockBean
    private UsuarioServicio usuarioServicio;
    @MockBean
    private UsuarioDAO usuarioDAO;

    @Test
    void formularioVacioNoMuestraResumenDeErrores() throws Exception {
        mvc.perform(get("/usuarios/registro"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("data-resumen-errores class=\"alert alert-danger d-none\"")))
                .andExpect(content().string(containsString("id=\"formularioRegistro\"")))
                .andExpect(content().string(containsString("novalidate")))
                .andExpect(content().string(containsString("data-error-para=\"nombres\"")))
                .andExpect(content().string(containsString("Perú (+51)")))
                .andExpect(content().string(containsString("/js/telefono-pais.js")))
                .andExpect(content().string(containsString("/js/registro-validacion.js")));
    }

    @Test
    void muestraElErrorDeLongitudDelTelefonoSegunElPais() throws Exception {
        mvc.perform(post("/usuarios/registro").with(csrf())
                        .param("nombres", "Ana")
                        .param("apellidos", "Pérez")
                        .param("identificacion", "12345678")
                        .param("edad", "20")
                        .param("correo", "ana@example.com")
                        .param("contrasena", "password123")
                        .param("paisTelefono", "PE")
                        .param("telefono", "9876543"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(
                        "El teléfono debe tener entre 8 y 9 dígitos para Perú")))
                .andExpect(content().string(containsString("is-invalid")));
    }

    @Test
    void muestraUnMensajePorCadaCampoInvalido() throws Exception {
        mvc.perform(post("/usuarios/registro").with(csrf())
                        .param("nombres", "An")
                        .param("apellidos", "Pe")
                        .param("identificacion", "12345")
                        .param("edad", "15")
                        .param("correo", "correo-invalido")
                        .param("contrasena", "corta"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("No se pudo crear tu cuenta. Revisa estos datos:")))
                .andExpect(content().string(containsString("Los nombres deben tener al menos 3 caracteres")))
                .andExpect(content().string(containsString("Los apellidos deben tener al menos 3 caracteres")))
                .andExpect(content().string(containsString("El DNI debe tener exactamente 8 dígitos")))
                .andExpect(content().string(containsString("La edad mínima es 16 años")))
                .andExpect(content().string(containsString("El correo debe tener un formato válido")))
                .andExpect(content().string(containsString("La contraseña debe tener al menos 8 caracteres")))
                .andExpect(content().string(containsString("is-invalid")));
    }

    @Test
    void muestraElErrorDeCorreoDuplicadoJuntoAlCampo() throws Exception {
        when(usuarioServicio.registrarUsuario(any())).thenThrow(
                new DatoRegistroInvalidoException("correo", "El correo electrónico ya está registrado"));

        mvc.perform(post("/usuarios/registro").with(csrf())
                        .param("nombres", "Ana")
                        .param("apellidos", "Pérez")
                        .param("identificacion", "12345678")
                        .param("edad", "20")
                        .param("correo", "ana@example.com")
                        .param("contrasena", "password123"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("El correo electrónico ya está registrado")))
                .andExpect(content().string(containsString("id=\"correo\"")))
                .andExpect(content().string(containsString("is-invalid")));
    }
}
