package com.congreso.seguridad;

import jakarta.servlet.ServletContext;
import jakarta.servlet.SessionTrackingMode;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

/** Evita que el JSESSIONID se reescriba en las URLs. */
class ConfiguracionSesionTest {

    @Test
    void soloSePermiteElRastreoDeSesionPorCookie() throws Exception {
        ServletContext servletContext = mock(ServletContext.class);

        new ConfiguracionSeguridad().sessionTrackingModes().onStartup(servletContext);

        verify(servletContext).setSessionTrackingModes(EnumSet.of(SessionTrackingMode.COOKIE));
    }
}
