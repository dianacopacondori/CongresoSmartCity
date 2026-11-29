package com.congreso.validacion;

import jakarta.validation.groups.Default;

/**
 * Grupo de validación aplicable solo al formulario de registro público.
 * Al extender Default, al validar este grupo también se ejecutan las
 * restricciones habituales de la entidad.
 */
public interface Registro extends Default {
}
