package com.congreso.controlador;

import com.congreso.modelo.Asistente;
import com.congreso.modelo.enums.RolUsuario;
import com.congreso.servicio.DatoRegistroInvalidoException;
import com.congreso.servicio.UsuarioServicio;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.servlet.view.InternalResourceViewResolver;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.never;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;
import static org.springframework.test.web.servlet.setup.MockMvcBuilders.standaloneSetup;

class UsuarioServletTest {

    private UsuarioServicio usuarioServicio;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        usuarioServicio = mock(UsuarioServicio.class);
        mvc = standaloneSetup(new UsuarioServlet(usuarioServicio))
                .setViewResolvers(new InternalResourceViewResolver("/WEB-INF/views/", ".jsp"))
                .build();
    }

    @Test
    void formularioDeRegistroUsaAsistente() throws Exception {
        mvc.perform(get("/usuarios/registro"))
                .andExpect(status().isOk())
                .andExpect(view().name("registro"))
                .andExpect(model().attribute("usuario", org.hamcrest.Matchers.instanceOf(Asistente.class)));
    }

    @Test
    void registroIgnoraRolEIdEnviadosPorElCliente() throws Exception {
        mvc.perform(post("/usuarios/registro")
                        .param("nombres", "Ana")
                        .param("apellidos", "Pérez")
                        .param("identificacion", "12345678")
                        .param("edad", "20")
                        .param("correo", "ana@example.com")
                        .param("contrasena", "password123")
                        .param("rol", "ADMINISTRADOR")
                        .param("codigo", "1"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/usuarios/login"));

        ArgumentCaptor<Asistente> captor = ArgumentCaptor.forClass(Asistente.class);
        verify(usuarioServicio).registrarUsuario(captor.capture());
        assertInstanceOf(Asistente.class, captor.getValue());
        assertEquals(RolUsuario.ASISTENTE, captor.getValue().getRol());
        assertNull(captor.getValue().getCodigo());
    }

    @Test
    void registroInvalidoConservaCamposNoSecretosYErrores() throws Exception {
        mvc.perform(post("/usuarios/registro")
                        .param("nombres", "")
                        .param("apellidos", "Quispe")
                        .param("identificacion", "87654321")
                        .param("correo", "correo-invalido")
                        .param("contrasena", "corta"))
                .andExpect(status().isOk())
                .andExpect(view().name("registro"))
                .andExpect(model().attributeHasFieldErrors("usuario", "nombres", "correo", "contrasena"))
                .andExpect(model().attribute("usuario", org.hamcrest.Matchers.hasProperty(
                        "apellidos", org.hamcrest.Matchers.is("Quispe"))))
                .andExpect(model().attribute("usuario", org.hamcrest.Matchers.hasProperty(
                        "contrasena", org.hamcrest.Matchers.nullValue())));

        verify(usuarioServicio, never()).registrarUsuario(any());
    }

    @Test
    void registroMuestraMensajesPropiosDeCadaValidador() throws Exception {
        mvc.perform(post("/usuarios/registro")
                        .param("nombres", "An")
                        .param("apellidos", "Pe")
                        .param("identificacion", "12345")
                        .param("edad", "15")
                        .param("correo", "ana@example.com")
                        .param("contrasena", "password123"))
                .andExpect(status().isOk())
                .andExpect(view().name("registro"))
                .andExpect(model().attributeHasFieldErrors("usuario",
                        "nombres", "apellidos", "identificacion", "edad"))
                .andExpect(model().attribute("org.springframework.validation.BindingResult.usuario",
                        org.hamcrest.Matchers.hasProperty("allErrors", org.hamcrest.Matchers.hasItems(
                                org.hamcrest.Matchers.hasProperty("defaultMessage",
                                        org.hamcrest.Matchers.is("Los nombres deben tener al menos 3 caracteres")),
                                org.hamcrest.Matchers.hasProperty("defaultMessage",
                                        org.hamcrest.Matchers.is("Los apellidos deben tener al menos 3 caracteres")),
                                org.hamcrest.Matchers.hasProperty("defaultMessage",
                                        org.hamcrest.Matchers.is("El DNI debe tener exactamente 8 dígitos")),
                                org.hamcrest.Matchers.hasProperty("defaultMessage",
                                        org.hamcrest.Matchers.is("La edad mínima es 16 años"))))));

        verify(usuarioServicio, never()).registrarUsuario(any());
    }

    @Test
    void registroExigeEdad() throws Exception {
        mvc.perform(post("/usuarios/registro")
                        .param("nombres", "Ana")
                        .param("apellidos", "Pérez")
                        .param("identificacion", "12345678")
                        .param("correo", "ana@example.com")
                        .param("contrasena", "password123"))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("usuario", "edad"));

        verify(usuarioServicio, never()).registrarUsuario(any());
    }

    @Test
    void registroCorreoDuplicadoMuestraErrorEnElCampoCorreo() throws Exception {
        when(usuarioServicio.registrarUsuario(any())).thenThrow(
                new DatoRegistroInvalidoException("correo", "El correo electrónico ya está registrado"));

        mvc.perform(registroValido())
                .andExpect(status().isOk())
                .andExpect(view().name("registro"))
                .andExpect(model().attributeHasFieldErrors("usuario", "correo"))
                .andExpect(model().attribute("org.springframework.validation.BindingResult.usuario",
                        org.hamcrest.Matchers.hasProperty("allErrors", org.hamcrest.Matchers.hasItem(
                                org.hamcrest.Matchers.hasProperty("defaultMessage",
                                        org.hamcrest.Matchers.is("El correo electrónico ya está registrado"))))))
                .andExpect(model().attribute("usuario", org.hamcrest.Matchers.hasProperty(
                        "contrasena", org.hamcrest.Matchers.nullValue())));
    }

    @Test
    void registroDniDuplicadoMuestraErrorEnElCampoDni() throws Exception {
        when(usuarioServicio.registrarUsuario(any())).thenThrow(
                new DatoRegistroInvalidoException("identificacion", "La identificación ya está registrada"));

        mvc.perform(registroValido())
                .andExpect(status().isOk())
                .andExpect(view().name("registro"))
                .andExpect(model().attributeHasFieldErrors("usuario", "identificacion"))
                .andExpect(model().attribute("org.springframework.validation.BindingResult.usuario",
                        org.hamcrest.Matchers.hasProperty("allErrors", org.hamcrest.Matchers.hasItem(
                                org.hamcrest.Matchers.hasProperty("defaultMessage",
                                        org.hamcrest.Matchers.is("La identificación ya está registrada"))))));
    }

    @Test
    void registroRechazaContrasenaMayorA72Bytes() throws Exception {
        mvc.perform(registroValido().param("contrasena", "a".repeat(73)))
                .andExpect(status().isOk())
                .andExpect(view().name("registro"))
                .andExpect(model().attributeHasFieldErrors("usuario", "contrasena"))
                .andExpect(model().attribute("org.springframework.validation.BindingResult.usuario",
                        org.hamcrest.Matchers.hasProperty("allErrors", org.hamcrest.Matchers.hasItem(
                                org.hamcrest.Matchers.hasProperty("defaultMessage",
                                        org.hamcrest.Matchers.is("La contraseña no puede exceder 72 bytes"))))));

        verify(usuarioServicio, never()).registrarUsuario(any());
    }

    @Test
    void registroMuestraErrorEnCamposOpcionalesDemasiadoLargos() throws Exception {
        mvc.perform(registroValido().param("procedencia", "x".repeat(101)))
                .andExpect(status().isOk())
                .andExpect(view().name("registro"))
                .andExpect(model().attributeHasFieldErrors("usuario", "procedencia"))
                .andExpect(model().attribute("org.springframework.validation.BindingResult.usuario",
                        org.hamcrest.Matchers.hasProperty("allErrors", org.hamcrest.Matchers.hasItem(
                                org.hamcrest.Matchers.hasProperty("defaultMessage",
                                        org.hamcrest.Matchers.is("La procedencia no puede exceder 100 caracteres"))))));

        verify(usuarioServicio, never()).registrarUsuario(any());
    }

    @Test
    void registroNormalizaTelefonoConElIndicativoDelPais() throws Exception {
        mvc.perform(registroValido()
                        .param("paisTelefono", "PE")
                        .param("telefono", "987 654 321"))
                .andExpect(status().is3xxRedirection());

        ArgumentCaptor<Asistente> captor = ArgumentCaptor.forClass(Asistente.class);
        verify(usuarioServicio).registrarUsuario(captor.capture());
        assertEquals("+51987654321", captor.getValue().getTelefono());
    }

    @Test
    void registroNoDuplicaElIndicativoSiElUsuarioLoEscribe() throws Exception {
        mvc.perform(registroValido()
                        .param("paisTelefono", "PE")
                        .param("telefono", "+51 987 654 321"))
                .andExpect(status().is3xxRedirection());

        ArgumentCaptor<Asistente> captor = ArgumentCaptor.forClass(Asistente.class);
        verify(usuarioServicio).registrarUsuario(captor.capture());
        assertEquals("+51987654321", captor.getValue().getTelefono());
    }

    @Test
    void registroTelefonoConLongitudInvalidaMuestraMensajePorPais() throws Exception {
        mvc.perform(registroValido()
                        .param("paisTelefono", "PE")
                        .param("telefono", "9876543"))
                .andExpect(status().isOk())
                .andExpect(view().name("registro"))
                .andExpect(model().attributeHasFieldErrors("usuario", "telefono"))
                .andExpect(model().attribute("org.springframework.validation.BindingResult.usuario",
                        org.hamcrest.Matchers.hasProperty("allErrors", org.hamcrest.Matchers.hasItem(
                                org.hamcrest.Matchers.hasProperty("defaultMessage",
                                        org.hamcrest.Matchers.is("El teléfono debe tener entre 8 y 9 dígitos para Perú (sin indicativo ni el 0 inicial)"))))));

        verify(usuarioServicio, never()).registrarUsuario(any());
    }

    @Test
    void registroTelefonoSinPaisMuestraErrorEnElSelector() throws Exception {
        mvc.perform(registroValido().param("telefono", "987654321"))
                .andExpect(status().isOk())
                .andExpect(view().name("registro"))
                .andExpect(model().attributeHasFieldErrors("usuario", "paisTelefono"));

        verify(usuarioServicio, never()).registrarUsuario(any());
    }

    /** Datos válidos para simular un fallo que sólo ocurre en el servicio. */
    private org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder registroValido() {
        return post("/usuarios/registro")
                .param("nombres", "Ana")
                .param("apellidos", "Pérez")
                .param("identificacion", "12345678")
                .param("edad", "20")
                .param("correo", "ana@example.com")
                .param("contrasena", "password123");
    }
}
