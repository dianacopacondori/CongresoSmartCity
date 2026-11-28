package com.congreso.servicio;

import com.congreso.dao.TokenRecuperacionDAO;
import com.congreso.dao.UsuarioDAO;
import com.congreso.interfaces.Notificador;
import com.congreso.modelo.Asistente;
import com.congreso.modelo.TokenRecuperacion;
import com.congreso.modelo.Usuario;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class RecuperacionServicioTest {
    private UsuarioDAO usuarioDAO;
    private TokenRecuperacionDAO tokenDAO;
    private Notificador notificador;
    private BCryptPasswordEncoder passwordEncoder;
    private RecuperacionServicio servicio;
    private Asistente usuario;

    @BeforeEach
    void setUp() {
        usuarioDAO = mock(UsuarioDAO.class);
        tokenDAO = mock(TokenRecuperacionDAO.class);
        notificador = mock(Notificador.class);
        passwordEncoder = new BCryptPasswordEncoder();
        servicio = new RecuperacionServicio(
                usuarioDAO, tokenDAO, passwordEncoder, notificador, "https://congreso.example.invalid");
        usuario = new Asistente();
        usuario.setCodigo(41L);
        usuario.setCorreo("ana@example.invalid");
        usuario.setContrasena(passwordEncoder.encode("anterior123"));
        when(usuarioDAO.findByCorreoIgnoreCase("ana@example.invalid")).thenReturn(Optional.of(usuario));
        when(tokenDAO.saveAndFlush(any(TokenRecuperacion.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void tokenValidoActualizaContrasenaYQuedaUsado() {
        UUID valor = UUID.randomUUID();
        TokenRecuperacion token = new TokenRecuperacion(valor, usuario.getCodigo(), LocalDateTime.now());
        when(tokenDAO.bloquearPorToken(valor)).thenReturn(Optional.of(token));

        assertTrue(servicio.restablecer(valor, "nuevaClave123"));

        assertTrue(passwordEncoder.matches("nuevaClave123", usuario.getContrasena()));
        assertFalse(passwordEncoder.matches("anterior123", usuario.getContrasena()));
        assertTrue(token.isUsado());
        verify(usuarioDAO).save(usuario);
    }

    @Test
    void tokenExpiradoSeRechazaYSeInvalida() {
        UUID valor = UUID.randomUUID();
        TokenRecuperacion token = new TokenRecuperacion(
                valor, usuario.getCodigo(), LocalDateTime.now().minusMinutes(31));
        when(tokenDAO.bloquearPorToken(valor)).thenReturn(Optional.of(token));

        assertFalse(servicio.restablecer(valor, "nuevaClave123"));

        assertTrue(token.isUsado());
        verify(usuarioDAO, never()).save(any(Usuario.class));
    }

    @Test
    void tokenYaUsadoSeRechaza() {
        UUID valor = UUID.randomUUID();
        TokenRecuperacion token = new TokenRecuperacion(valor, usuario.getCodigo(), LocalDateTime.now());
        token.marcarUsado();
        when(tokenDAO.bloquearPorToken(valor)).thenReturn(Optional.of(token));

        assertFalse(servicio.restablecer(valor, "nuevaClave123"));

        verify(usuarioDAO, never()).save(any(Usuario.class));
    }

    @Test
    void correoInexistenteNoCreaTokenNiNotificacion() {
        when(usuarioDAO.findByCorreoIgnoreCase("noexiste@example.invalid")).thenReturn(Optional.empty());

        servicio.solicitar("noexiste@example.invalid");

        verify(tokenDAO, never()).saveAndFlush(any());
        verify(notificador, never()).enviar(anyString(), anyString(), anyString());
    }

    @Test
    void solicitudPersisteTokenAntesDeNotificar() {
        when(notificador.enviar(anyString(), anyString(), anyString()))
                .thenAnswer(invocation -> {
                    verify(tokenDAO).saveAndFlush(any(TokenRecuperacion.class));
                    return null;
                });

        servicio.solicitar("ana@example.invalid");

        verify(tokenDAO).saveAndFlush(any(TokenRecuperacion.class));
        verify(notificador).enviar(eq("ana@example.invalid"), anyString(), contains("https://congreso.example.invalid/recuperar/"));
    }
}
