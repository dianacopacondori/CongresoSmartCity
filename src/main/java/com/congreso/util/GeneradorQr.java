package com.congreso.util;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.WriterException;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Map;

/**
 * Genera el QR del fotocheck como PNG en memoria, sin escribir archivos.
 * El contenido es el código numérico que ya se utiliza en el control de
 * asistencia, de modo que al escanearlo se obtiene ese mismo código.
 */
public final class GeneradorQr {

    private static final int TAMANIO = 240;

    private GeneradorQr() {
    }

    public static byte[] generarPng(String contenido) {
        BitMatrix matriz = construirMatriz(contenido);
        try {
            ByteArrayOutputStream salida = new ByteArrayOutputStream();
            MatrixToImageWriter.writeToStream(matriz, "PNG", salida);
            return salida.toByteArray();
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo generar el código QR", e);
        }
    }

    /** Versión RGB en memoria para incrustar el mismo QR dentro del PDF. */
    public static ImagenRgb generarRgb(String contenido) {
        BitMatrix matriz = construirMatriz(contenido);
        int ancho = matriz.getWidth();
        int alto = matriz.getHeight();
        byte[] pixeles = new byte[ancho * alto * 3];
        int posicion = 0;
        for (int y = 0; y < alto; y++) {
            for (int x = 0; x < ancho; x++) {
                byte tono = matriz.get(x, y) ? (byte) 0 : (byte) 255;
                pixeles[posicion++] = tono;
                pixeles[posicion++] = tono;
                pixeles[posicion++] = tono;
            }
        }
        return new ImagenRgb(pixeles, ancho, alto);
    }

    private static BitMatrix construirMatriz(String contenido) {
        if (contenido == null || contenido.isBlank()) {
            throw new IllegalArgumentException("El contenido del QR no puede estar vacío");
        }
        Map<EncodeHintType, Object> opciones = Map.of(
                EncodeHintType.CHARACTER_SET, "UTF-8",
                EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.M,
                EncodeHintType.MARGIN, 1);
        try {
            return new QRCodeWriter().encode(
                    contenido, BarcodeFormat.QR_CODE, TAMANIO, TAMANIO, opciones);
        } catch (WriterException e) {
            throw new IllegalStateException("No se pudo generar el código QR", e);
        }
    }
}
