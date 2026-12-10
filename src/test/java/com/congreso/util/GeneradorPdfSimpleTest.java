package com.congreso.util;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GeneradorPdfSimpleTest {

    @Test
    void pdfSinImagenSigueSiendoValido() {
        String pdf = new String(GeneradorPdfSimple.generar(List.of("linea 1", "linea 2"), 5),
                StandardCharsets.ISO_8859_1);
        assertTrue(pdf.startsWith("%PDF-1.4"));
        assertFalse(pdf.contains("/Subtype /Image"));
        assertTrue(pdf.contains("%%EOF"));
    }

    @Test
    void pdfConQrIncluyeElXObjectYLoDibuja() {
        ImagenRgb qr = GeneradorQr.generarRgb("12");
        String pdf = new String(GeneradorPdfSimple.generar(
                List.of("FOTOCHECK DIGITAL", "Codigo: 12"), 5, qr), StandardCharsets.ISO_8859_1);

        assertTrue(pdf.startsWith("%PDF-1.4"));
        assertTrue(pdf.contains("/Subtype /Image"));
        assertTrue(pdf.contains("/ColorSpace /DeviceRGB"));
        assertTrue(pdf.contains("/Filter /FlateDecode"));
        assertTrue(pdf.contains("/Im0 Do"));
        assertTrue(pdf.contains("/XObject << /Im0"));
        assertTrue(pdf.contains("%%EOF"));
    }
}
