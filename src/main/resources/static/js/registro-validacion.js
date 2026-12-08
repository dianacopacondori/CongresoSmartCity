/*
 * Validación del formulario de registro en cliente.
 *
 * Se ejecuta en cada envío (botón "Crear mi cuenta") y recalcula todas las
 * alertas: limpia las anteriores, muestra un mensaje por dato incorrecto y
 * actualiza el resumen. La validación del servidor sigue siendo la fuente de
 * verdad; este script sólo evita que queden mensajes obsoletos cuando el
 * navegador bloquea el envío por las restricciones HTML5.
 * Sin librerías: archivo externo para cumplir el CSP (script-src 'self').
 */
(function () {
  'use strict';

  var form = document.getElementById('formularioRegistro');
  if (!form) {
    return;
  }

  var resumen = form.querySelector('[data-resumen-errores]');
  var listaResumen = resumen ? resumen.querySelector('ul') : null;

  function valor(campo) {
    var elemento = document.getElementById(campo);
    return elemento ? elemento.value : '';
  }

  function longitudBytes(texto) {
    if (typeof TextEncoder !== 'undefined') {
      return new TextEncoder().encode(texto).length;
    }
    return unescape(encodeURIComponent(texto)).length;
  }

  function digitosTelefono(numero, indicativo) {
    var digitos = numero.replace(/\D/g, '');
    var codigo = indicativo.replace('+', '');
    if (digitos.indexOf(codigo) === 0 && digitos.length > codigo.length) {
      digitos = digitos.substring(codigo.length);
    }
    return digitos;
  }

  function validar() {
    var errores = [];

    function fail(campo, mensaje) {
      errores.push({ campo: campo, mensaje: mensaje });
    }

    var nombres = valor('nombres').trim();
    if (!nombres) {
      fail('nombres', 'Los nombres son obligatorios');
    } else if (nombres.length < 3) {
      fail('nombres', 'Los nombres deben tener al menos 3 caracteres');
    } else if (nombres.length > 100) {
      fail('nombres', 'Los nombres no pueden exceder 100 caracteres');
    }

    var apellidos = valor('apellidos').trim();
    if (!apellidos) {
      fail('apellidos', 'Los apellidos son obligatorios');
    } else if (apellidos.length < 3) {
      fail('apellidos', 'Los apellidos deben tener al menos 3 caracteres');
    } else if (apellidos.length > 100) {
      fail('apellidos', 'Los apellidos no pueden exceder 100 caracteres');
    }

    var identificacion = valor('identificacion').trim();
    if (!identificacion) {
      fail('identificacion', 'La identificación es obligatoria');
    } else if (!/^\d{8}$/.test(identificacion)) {
      fail('identificacion', 'El DNI debe tener exactamente 8 dígitos');
    }

    var edad = valor('edad');
    if (!edad) {
      fail('edad', 'Debe indicar su edad');
    } else if (Number(edad) < 16) {
      fail('edad', 'La edad mínima es 16 años');
    } else if (Number(edad) > 100) {
      fail('edad', 'La edad máxima es 100 años');
    }

    var correo = valor('correo').trim();
    if (!correo) {
      fail('correo', 'El correo es obligatorio');
    } else if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(correo)) {
      fail('correo', 'El correo debe tener un formato válido');
    }

    var contrasena = valor('contrasena');
    if (!contrasena) {
      fail('contrasena', 'La contraseña es obligatoria');
    } else if (contrasena.length < 8) {
      fail('contrasena', 'La contraseña debe tener al menos 8 caracteres');
    } else if (longitudBytes(contrasena) > 72) {
      fail('contrasena', 'La contraseña no puede exceder 72 bytes');
    }

    var pais = document.getElementById('paisTelefono');
    var opcion = pais && pais.selectedIndex >= 0 ? pais.options[pais.selectedIndex] : null;
    var codigoPais = pais ? pais.value : '';
    var telefono = valor('telefono').trim();

    if (telefono && !codigoPais) {
      fail('paisTelefono', 'Selecciona el país del teléfono');
    } else if (codigoPais && !telefono) {
      fail('telefono', 'Indica el número de teléfono');
    } else if (telefono && codigoPais && opcion) {
      if (!/^[0-9\s()+-]+$/.test(telefono)) {
        fail('telefono', 'El teléfono sólo admite dígitos, espacios, guiones, paréntesis y el signo +');
      } else {
        var indicativo = opcion.getAttribute('data-indicativo') || '';
        var min = parseInt(opcion.getAttribute('data-min'), 10);
        var max = parseInt(opcion.getAttribute('data-max'), 10);
        var nombre = opcion.getAttribute('data-nombre') || '';
        var digitos = digitosTelefono(telefono, indicativo);

        if (digitos.length < min || digitos.length > max) {
          fail('telefono', 'El teléfono debe tener entre ' + min + ' y ' + max
            + ' dígitos para ' + nombre + ' (sin indicativo ni el 0 inicial)');
        } else if (indicativo.length - 1 + digitos.length > 15) {
          fail('telefono', 'El número internacional no puede superar los 15 dígitos');
        }
      }
    }

    [
      ['procedencia', 'La procedencia no puede exceder 100 caracteres'],
      ['ocupacion', 'La ocupación no puede exceder 100 caracteres'],
      ['universidad', 'La universidad no puede exceder 100 caracteres'],
      ['empresa', 'La empresa no puede exceder 100 caracteres']
    ].forEach(function (regla) {
      if (valor(regla[0]).length > 100) {
        fail(regla[0], regla[1]);
      }
    });

    return errores;
  }

  function limpiar() {
    form.querySelectorAll('[data-error-para]').forEach(function (contenedor) {
      contenedor.textContent = '';
    });
    form.querySelectorAll('.is-invalid').forEach(function (campo) {
      campo.classList.remove('is-invalid');
    });
    if (listaResumen) {
      listaResumen.textContent = '';
    }
    if (resumen) {
      resumen.classList.add('d-none');
    }
  }

  function pintar(errores) {
    errores.forEach(function (error) {
      var contenedor = form.querySelector('[data-error-para="' + error.campo + '"]');
      if (contenedor) {
        contenedor.textContent = error.mensaje;
      }
      var campo = document.getElementById(error.campo);
      if (campo) {
        campo.classList.add('is-invalid');
      }
      if (listaResumen) {
        var item = document.createElement('li');
        item.textContent = error.mensaje;
        listaResumen.appendChild(item);
      }
    });
    if (resumen && errores.length > 0) {
      resumen.classList.remove('d-none');
    }
    if (errores.length > 0) {
      var primero = document.getElementById(errores[0].campo);
      if (primero && typeof primero.focus === 'function') {
        primero.focus();
      }
    }
  }

  form.addEventListener('submit', function (evento) {
    evento.preventDefault();
    limpiar();
    var errores = validar();
    pintar(errores);
    if (errores.length === 0) {
      form.submit();
    }
  });
})();
