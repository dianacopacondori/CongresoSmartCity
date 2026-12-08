package com.congreso.util;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CatalogoTelefonicoTest {

    @Test
    void catalogoSoloIncluyeAmericaLatina() {
        assertEquals(20, CatalogoTelefonico.todos().size());
        assertTrue(CatalogoTelefonico.buscar("PE").isPresent());
        assertTrue(CatalogoTelefonico.buscar("BR").isPresent());
        assertTrue(CatalogoTelefonico.buscar("MX").isPresent());
        assertTrue(CatalogoTelefonico.buscar("ES").isEmpty(), "España no es parte del catálogo");
        assertTrue(CatalogoTelefonico.buscar("US").isEmpty(), "Estados Unidos no es parte del catálogo");
    }

    @Test
    void peruTieneIndicativoYLongitudesCorrectas() {
        CatalogoTelefonico.PaisTelefono peru = CatalogoTelefonico.buscar("PE").orElseThrow();
        assertEquals("+51", peru.getIndicativo());
        assertEquals(8, peru.getMinDigitos());
        assertEquals(9, peru.getMaxDigitos());
        assertEquals("Perú (+51)", peru.getEtiqueta());
    }

    @Test
    void losCodigosSonUnicosYLosIndicativosEmpiezanConMas() {
        Set<String> codigos = new HashSet<>();
        for (CatalogoTelefonico.PaisTelefono pais : CatalogoTelefonico.todos()) {
            assertTrue(codigos.add(pais.getCodigo()), "Código duplicado: " + pais.getCodigo());
            assertTrue(pais.getIndicativo().startsWith("+"));
            assertTrue(pais.getMinDigitos() > 0 && pais.getMaxDigitos() >= pais.getMinDigitos());
        }
    }
}
