(function () {
  'use strict';

  var MESES = ['enero', 'febrero', 'marzo', 'abril', 'mayo', 'junio',
    'julio', 'agosto', 'septiembre', 'octubre', 'noviembre', 'diciembre'];

  function parsearFecha(valor) {
    if (!valor || valor.length < 10) return null;
    var partes = valor.substring(0, 10).split('-');
    var fecha = new Date(Number(partes[0]), Number(partes[1]) - 1, Number(partes[2]));
    return isNaN(fecha.getTime()) ? null : fecha;
  }

  function claveFecha(fecha) {
    return fecha.getFullYear() + '-'
      + String(fecha.getMonth() + 1).padStart(2, '0') + '-'
      + String(fecha.getDate()).padStart(2, '0');
  }

  function inicioDeSemana(fecha) {
    var inicio = new Date(fecha.getFullYear(), fecha.getMonth(), fecha.getDate());
    var dia = inicio.getDay();
    var desplazamiento = dia === 0 ? -6 : 1 - dia;
    inicio.setDate(inicio.getDate() + desplazamiento);
    return inicio;
  }

  function mismoDia(a, b) {
    return claveFecha(a) === claveFecha(b);
  }

  function actividadesDeLaSemana(inicio, fin) {
    var resultados = {};
    document.querySelectorAll('.js-actividad[data-fecha]').forEach(function (tarjeta) {
      var fecha = parsearFecha(tarjeta.getAttribute('data-fecha'));
      if (!fecha || fecha < inicio || fecha > fin) return;
      var clave = claveFecha(fecha);
      if (!resultados[clave]) resultados[clave] = [];
      resultados[clave].push({
        horario: tarjeta.getAttribute('data-horario') || '',
        titulo: tarjeta.getAttribute('data-titulo') || 'Actividad'
      });
    });
    return resultados;
  }

  function crearColumna(documento, dia, fechaActividad, porFecha) {
    var columna = documento.createElement('div');
    columna.className = 'mini-calendario-dia';

    var nombre = documento.createElement('span');
    nombre.className = 'mini-calendario-nombre';
    nombre.textContent = dia.toLocaleDateString('es', { weekday: 'short' }).replace('.', '');
    columna.appendChild(nombre);

    var numero = documento.createElement('strong');
    numero.className = 'mini-calendario-numero';
    numero.textContent = String(dia.getDate());
    columna.appendChild(numero);

    var mes = documento.createElement('small');
    mes.className = 'mini-calendario-mes';
    mes.textContent = MESES[dia.getMonth()].substring(0, 3);
    columna.appendChild(mes);

    var actividades = porFecha[claveFecha(dia)] || [];
    actividades.slice(0, 2).forEach(function (actividad) {
      var evento = documento.createElement('span');
      evento.className = 'mini-calendario-evento';
      evento.textContent = (actividad.horario ? actividad.horario + ' ' : '') + actividad.titulo;
      columna.appendChild(evento);
    });
    if (actividades.length > 2) {
      var mas = documento.createElement('small');
      mas.className = 'mini-calendario-mas';
      mas.textContent = '+' + (actividades.length - 2) + ' más';
      columna.appendChild(mas);
    }

    if (mismoDia(dia, fechaActividad)) {
      columna.classList.add('mini-calendario-dia-activo');
      var etiqueta = documento.createElement('span');
      etiqueta.className = 'visually-hidden';
      etiqueta.textContent = 'Actividad seleccionada';
      columna.appendChild(etiqueta);
    }
    return columna;
  }

  function pintarCalendario(modal) {
    var contenedor = modal.querySelector('[data-calendario]');
    if (!contenedor) return;

    var fecha = parsearFecha(modal.getAttribute('data-fecha'));
    if (!fecha) {
      contenedor.textContent = 'Fecha no disponible.';
      return;
    }

    var inicio = inicioDeSemana(fecha);
    var fin = new Date(inicio.getFullYear(), inicio.getMonth(), inicio.getDate() + 6);
    var porFecha = actividadesDeLaSemana(inicio, fin);
    var fragmento = document.createDocumentFragment();

    for (var i = 0; i < 7; i++) {
      var dia = new Date(inicio.getFullYear(), inicio.getMonth(), inicio.getDate() + i);
      fragmento.appendChild(crearColumna(document, dia, fecha, porFecha));
    }

    while (contenedor.firstChild) contenedor.removeChild(contenedor.firstChild);
    contenedor.appendChild(fragmento);
  }

  document.addEventListener('DOMContentLoaded', function () {
    document.querySelectorAll('.modal.js-modal-inscripcion').forEach(function (modal) {
      modal.addEventListener('show.bs.modal', function () {
        pintarCalendario(modal);
      });
    });
  });
})();
