package com.congreso.servicio;

/**
 * Error de validación producido al registrar un usuario, asociado al campo
 * concreto del formulario que debe corregirse.
 *
 * <p>Permite que el controlador muestre el mensaje junto al dato incorrecto
 * en lugar de dejarlo como un aviso genérico.</p>
 */
public class DatoRegistroInvalidoException extends IllegalArgumentException {

    private final String campo;

    public DatoRegistroInvalidoException(String campo, String mensaje) {
        super(mensaje);
        this.campo = campo;
    }

    /** Nombre del campo del formulario que originó el error. */
    public String getCampo() {
        return campo;
    }
}
