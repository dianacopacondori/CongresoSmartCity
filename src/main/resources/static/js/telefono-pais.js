/*
 * Ayuda contextual para el teléfono del formulario de registro.
 * Sin dependencias: lee los datos de la opción seleccionada (indicativo y
 * longitudes) y actualiza la pista visible bajo el campo.
 */
(function () {
  'use strict';

  var pais = document.getElementById('paisTelefono');
  var telefono = document.getElementById('telefono');
  var ayuda = document.getElementById('ayudaTelefono');

  if (!pais || !telefono || !ayuda) {
    return;
  }

  function actualizar() {
    var opcion = pais.options[pais.selectedIndex];
    if (!opcion || !opcion.value) {
      ayuda.textContent = 'Elige el país para ver cuántos dígitos se esperan.';
      telefono.placeholder = 'Ej. 987 654 321';
      return;
    }

    var min = opcion.getAttribute('data-min');
    var max = opcion.getAttribute('data-max');
    var indicativo = opcion.getAttribute('data-indicativo') || '';
    var longitud = min === max
      ? min + ' dígitos'
      : 'entre ' + min + ' y ' + max + ' dígitos';

    ayuda.textContent = opcion.getAttribute('data-nombre') + ': ' + longitud
      + ' (sin el ' + indicativo + ' ni el 0 inicial).';
    telefono.placeholder = min === max ? '0'.repeat(Number(min)) : 'Número local';
  }

  pais.addEventListener('change', actualizar);
  actualizar();
})();
