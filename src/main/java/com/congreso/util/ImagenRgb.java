package com.congreso.util;

/** Imagen en memoria en formato RGB (3 bytes por píxel) para incrustar en un PDF. */
public final class ImagenRgb {

    private final byte[] pixeles;
    private final int ancho;
    private final int alto;

    public ImagenRgb(byte[] pixeles, int ancho, int alto) {
        if (pixeles == null || ancho <= 0 || alto <= 0 || pixeles.length != ancho * alto * 3) {
            throw new IllegalArgumentException("Datos de imagen RGB no válidos");
        }
        this.pixeles = pixeles;
        this.ancho = ancho;
        this.alto = alto;
    }

    public byte[] getPixeles() { return pixeles; }
    public int getAncho() { return ancho; }
    public int getAlto() { return alto; }
}
