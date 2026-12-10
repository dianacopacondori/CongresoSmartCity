package com.congreso.util;

import java.awt.Color;
import com.lowagie.text.Document;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.BaseFont;
import com.lowagie.text.pdf.PdfContentByte;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfPageEventHelper;
import com.lowagie.text.pdf.PdfWriter;

import java.io.ByteArrayOutputStream;
import java.util.List;

/**
 * Genera los reportes PDF con OpenPDF: cabecera, tabla con columnas reales,
 * filas alternas y numeración de páginas. Sustituye al texto plano sin quitar
 * el generador sencillo que se usa en el fotocheck.
 */
public final class GeneradorPdfReportes {

    private static final Color AZUL = new Color(31, 58, 95);
    private static final Color CABECERA = new Color(236, 240, 245);
    private static final Color BORDE = new Color(214, 220, 228);
    private static final Color FILA_ALTERNA = new Color(249, 250, 252);
    private static final float MARGEN = 36f;

    private GeneradorPdfReportes() {
    }

    public static byte[] generar(String titulo, String generado, String filtros,
                                 List<String> cabeceras, List<List<String>> filas) {
        ByteArrayOutputStream salida = new ByteArrayOutputStream();
        Document documento = new Document(PageSize.A4.rotate(), MARGEN, MARGEN, MARGEN, MARGEN + 12);
        try {
            PdfWriter escritor = PdfWriter.getInstance(documento, salida);
            escritor.setPageEvent(new PieDePagina());
            documento.open();

            Paragraph tituloTexto = new Paragraph(titulo,
                    new Font(Font.HELVETICA, 16, Font.BOLD, AZUL));
            tituloTexto.setSpacingAfter(6);
            documento.add(tituloTexto);
            documento.add(new Paragraph("Generado: " + generado,
                    new Font(Font.HELVETICA, 9, Font.NORMAL, Color.GRAY)));
            documento.add(new Paragraph("Filtros: " + (filtros == null || filtros.isBlank() ? "ninguno" : filtros),
                    new Font(Font.HELVETICA, 9, Font.NORMAL, Color.GRAY)));
            documento.add(new Paragraph(" "));

            PdfPTable tabla = new PdfPTable(Math.max(1, cabeceras.size()));
            tabla.setWidthPercentage(100);
            tabla.setHeaderRows(1);
            tabla.setSpacingBefore(2);

            Font fuenteCabecera = new Font(Font.HELVETICA, 9, Font.BOLD, AZUL);
            Font fuenteCelda = new Font(Font.HELVETICA, 8, Font.NORMAL, Color.DARK_GRAY);
            for (String cabecera : cabeceras) {
                PdfPCell celda = new PdfPCell(new Phrase(cabecera, fuenteCabecera));
                celda.setBackgroundColor(CABECERA);
                celda.setBorderColor(BORDE);
                celda.setPadding(5);
                tabla.addCell(celda);
            }

            if (filas == null || filas.isEmpty()) {
                PdfPCell celda = new PdfPCell(new Phrase("No se encontraron resultados.", fuenteCelda));
                celda.setColspan(Math.max(1, cabeceras.size()));
                celda.setPadding(6);
                tabla.addCell(celda);
            } else {
                int numeroFila = 0;
                for (List<String> fila : filas) {
                    for (int i = 0; i < cabeceras.size(); i++) {
                        String valor = fila != null && i < fila.size() && fila.get(i) != null ? fila.get(i) : "";
                        PdfPCell celda = new PdfPCell(new Phrase(valor, fuenteCelda));
                        celda.setBorderColor(BORDE);
                        celda.setPadding(4);
                        if (numeroFila % 2 == 1) {
                            celda.setBackgroundColor(FILA_ALTERNA);
                        }
                        tabla.addCell(celda);
                    }
                    numeroFila++;
                }
            }
            documento.add(tabla);
        } finally {
            if (documento.isOpen()) {
                documento.close();
            }
        }
        return salida.toByteArray();
    }

    /** Pie de página con numeración, sin datos del asistente. */
    private static final class PieDePagina extends PdfPageEventHelper {
        @Override
        public void onEndPage(PdfWriter writer, Document document) {
            try {
                PdfContentByte contenido = writer.getDirectContent();
                contenido.beginText();
                contenido.setFontAndSize(BaseFont.createFont(BaseFont.HELVETICA, BaseFont.WINANSI, false), 8);
                contenido.setColorFill(Color.GRAY);
                contenido.showTextAligned(PdfContentByte.ALIGN_RIGHT,
                        "Página " + writer.getPageNumber(),
                        PageSize.A4.getRight() - MARGEN, MARGEN / 2, 0);
                contenido.endText();
            } catch (Exception e) {
                // Si no se puede escribir el pie, el reporte principal sigue siendo válido.
            }
        }
    }
}
