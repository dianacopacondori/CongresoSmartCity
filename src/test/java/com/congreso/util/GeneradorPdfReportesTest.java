package com.congreso.util;

import com.lowagie.text.pdf.PdfReader;
import com.lowagie.text.pdf.parser.PdfTextExtractor;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

class GeneradorPdfReportesTest {

    @Test
    void generaReporteConTablaYCabeceras() throws Exception {
        byte[] pdf = GeneradorPdfReportes.generar(
                "Reporte: PAGOS", "2026-12-10 10:00", "ninguno",
                List.of("Código", "Importe", "Asistente"),
                List.of(List.of("7", "50.0", "ana@example.invalid")));

        assertTrue(new String(Arrays.copyOf(pdf, 8), java.nio.charset.StandardCharsets.ISO_8859_1)
                .startsWith("%PDF-1."));

        PdfReader lector = new PdfReader(new ByteArrayInputStream(pdf));
        try {
            String texto = new PdfTextExtractor(lector).getTextFromPage(1);
            assertTrue(texto.contains("Reporte: PAGOS"));
            assertTrue(texto.contains("Código"));
            assertTrue(texto.contains("ana@example.invalid"));
            assertTrue(texto.contains("Página 1"));
        } finally {
            lector.close();
        }
    }

    @Test
    void sinResultadosMuestraMensaje() throws Exception {
        byte[] pdf = GeneradorPdfReportes.generar(
                "Reporte: ASISTENTES", "2026-12-10 10:00", "ninguno",
                List.of("Código", "Correo"), List.of());

        PdfReader lector = new PdfReader(new ByteArrayInputStream(pdf));
        try {
            String texto = new PdfTextExtractor(lector).getTextFromPage(1);
            assertTrue(texto.contains("No se encontraron resultados."));
        } finally {
            lector.close();
        }
    }
}
