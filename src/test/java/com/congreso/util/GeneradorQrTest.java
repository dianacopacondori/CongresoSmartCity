package com.congreso.util;

import com.google.zxing.BinaryBitmap;
import com.google.zxing.MultiFormatReader;
import com.google.zxing.client.j2se.BufferedImageLuminanceSource;
import com.google.zxing.common.HybridBinarizer;
import com.google.zxing.Result;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GeneradorQrTest {

    @Test
    void generaUnPngQueCodificaElCodigoDelFotocheck() throws Exception {
        byte[] png = GeneradorQr.generarPng("12");

        assertTrue(png.length > 100);
        assertArrayEquals(new byte[]{(byte) 0x89, 'P', 'N', 'G', 13, 10, 26, 10}, Arrays.copyOf(png, 8));

        BufferedImage imagen = ImageIO.read(new ByteArrayInputStream(png));
        Result resultado = new MultiFormatReader().decode(
                new BinaryBitmap(new HybridBinarizer(new BufferedImageLuminanceSource(imagen))));
        assertEquals("12", resultado.getText());
    }

    @Test
    void contenidoVacioSeRechaza() {
        assertThrows(IllegalArgumentException.class, () -> GeneradorQr.generarPng("  "));
    }
}
