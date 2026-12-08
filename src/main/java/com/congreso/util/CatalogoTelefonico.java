package com.congreso.util;

import java.util.List;
import java.util.Optional;

/**
 * Catálogo estático de indicativos telefónicos de América Latina.
 *
 * <p>Datos derivados de la metadata pública de libphonenumber-js (MIT) y de
 * mledoze/countries (MIT). Se incluyen como datos estáticos para no añadir
 * dependencias ni librerías de cliente (la aplicación usa CSP estricto).</p>
 */
public final class CatalogoTelefonico {

    private CatalogoTelefonico() {
    }

    /** País con su indicativo y longitud nacional posible del número. */
    public static final class PaisTelefono {
        private final String codigo;
        private final String nombre;
        private final String indicativo;
        private final int minDigitos;
        private final int maxDigitos;

        private PaisTelefono(String codigo, String nombre, String indicativo,
                             int minDigitos, int maxDigitos) {
            this.codigo = codigo;
            this.nombre = nombre;
            this.indicativo = indicativo;
            this.minDigitos = minDigitos;
            this.maxDigitos = maxDigitos;
        }

        public String getCodigo() { return codigo; }
        public String getNombre() { return nombre; }
        public String getIndicativo() { return indicativo; }
        public int getMinDigitos() { return minDigitos; }
        public int getMaxDigitos() { return maxDigitos; }

        /** Etiqueta mostrada en el selector. */
        public String getEtiqueta() { return nombre + " (" + indicativo + ")"; }
    }

    private static final List<PaisTelefono> PAISES = List.of(
        p("AR", "Argentina", "+54", 10, 11),
        p("BO", "Bolivia", "+591", 8, 9),
        p("BR", "Brasil", "+55", 8, 11),
        p("CL", "Chile", "+56", 9, 11),
        p("CO", "Colombia", "+57", 8, 11),
        p("CR", "Costa Rica", "+506", 8, 10),
        p("CU", "Cuba", "+53", 6, 10),
        p("EC", "Ecuador", "+593", 8, 11),
        p("SV", "El Salvador", "+503", 7, 11),
        p("GT", "Guatemala", "+502", 8, 11),
        p("HN", "Honduras", "+504", 8, 11),
        p("MX", "México", "+52", 10, 10),
        p("NI", "Nicaragua", "+505", 8, 8),
        p("PA", "Panamá", "+507", 7, 11),
        p("PY", "Paraguay", "+595", 6, 11),
        p("PE", "Perú", "+51", 8, 9),
        p("PR", "Puerto Rico", "+1", 10, 10),
        p("DO", "República Dominicana", "+1", 10, 10),
        p("UY", "Uruguay", "+598", 4, 13),
        p("VE", "Venezuela", "+58", 10, 10)
    );

    /** Países de América Latina ordenados por nombre, para el selector del formulario. */
    public static List<PaisTelefono> todos() {
        return PAISES;
    }

    public static Optional<PaisTelefono> buscar(String codigo) {
        if (codigo == null) {
            return Optional.empty();
        }
        String normalizado = codigo.trim().toUpperCase();
        return PAISES.stream()
                .filter(p -> p.getCodigo().equals(normalizado))
                .findFirst();
    }

    private static PaisTelefono p(String codigo, String nombre, String indicativo,
                                  int minDigitos, int maxDigitos) {
        return new PaisTelefono(codigo, nombre, indicativo, minDigitos, maxDigitos);
    }
}
