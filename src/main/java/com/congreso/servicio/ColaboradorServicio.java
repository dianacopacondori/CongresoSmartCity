package com.congreso.servicio;

import com.congreso.dao.ColaboradorDAO;
import com.congreso.dao.UsuarioDAO;
import com.congreso.modelo.Colaborador;
import com.congreso.modelo.enums.EstadoUsuario;
import com.congreso.modelo.enums.RolUsuario;
import com.congreso.seguridad.RegistroAuditoria;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

@Service
@Transactional
public class ColaboradorServicio {

    private final ColaboradorDAO colaboradorDAO;
    private final UsuarioDAO usuarioDAO;

    @Autowired
    public ColaboradorServicio(ColaboradorDAO colaboradorDAO, UsuarioDAO usuarioDAO) {
        this.colaboradorDAO = colaboradorDAO;
        this.usuarioDAO = usuarioDAO;
    }

    public Colaborador registrarColaborador(Colaborador colaborador) {
        validarRolColaborador(colaborador);
        validarUnicidad(colaborador, null);
        return colaboradorDAO.saveAndFlush(colaborador);
    }

    public List<Colaborador> listarColaboradores() {
        return colaboradorDAO.findAll();
    }

    public List<Colaborador> buscarColaboradores(String busqueda, RolUsuario tipo, EstadoUsuario estado) {
        String texto = busqueda == null ? "" : busqueda.trim().toLowerCase(Locale.ROOT);
        Long codigo = null;
        if (!texto.isEmpty()) {
            try {
                codigo = Long.valueOf(texto);
            } catch (NumberFormatException ignored) {
                // La búsqueda de texto también incluye código e institución.
            }
        }
        final Long codigoBuscado = codigo;
        return colaboradorDAO.findAll().stream()
                .filter(c -> tipo == null || c.getTipoColaborador() == tipo)
                .filter(c -> estado == null || c.getEstado() == estado)
                .filter(c -> texto.isEmpty() || (codigoBuscado != null && codigoBuscado.equals(c.getCodigo()))
                        || contiene(c.getNombres(), texto) || contiene(c.getApellidos(), texto)
                        || contiene(c.getIdentificacion(), texto) || contiene(c.getCorreo(), texto)
                        || contiene(c.getInstitucion(), texto))
                .sorted(Comparator.comparing(Colaborador::getCodigo))
                .toList();
    }

    public Colaborador buscarPorId(Long codigo) {
        return colaboradorDAO.findById(codigo)
                .orElseThrow(() -> new IllegalArgumentException("Colaborador no encontrado"));
    }

    public Colaborador actualizarColaborador(Long codigo, Colaborador datos) {
        Colaborador existente = buscarPorId(codigo);
        validarRolColaborador(datos);
        validarUnicidad(datos, codigo);
        if (existente.getTipoColaborador() != datos.getTipoColaborador()
                && (!existente.getPonencias().isEmpty() || !existente.getTalleres().isEmpty())) {
            throw new IllegalArgumentException(
                    "No se puede cambiar el tipo de un colaborador con actividades asignadas");
        }

        existente.setNombres(datos.getNombres());
        existente.setApellidos(datos.getApellidos());
        existente.setIdentificacion(datos.getIdentificacion());
        existente.setCorreo(datos.getCorreo());
        existente.setTelefono(datos.getTelefono());
        existente.setInstitucion(datos.getInstitucion());
        existente.setTipoColaborador(datos.getTipoColaborador());
        existente.setRol(datos.getTipoColaborador());
        existente.setEstado(datos.getEstado());
        if (datos.getContrasena() != null && !datos.getContrasena().isBlank()) {
            existente.setContrasena(datos.getContrasena());
        }
        return colaboradorDAO.saveAndFlush(existente);
    }

    /**
     * Baja lógica: conserva la fila y sus ponencias/talleres para mantener la
     * trazabilidad de las actividades del congreso.
     */
    public Colaborador darDeBaja(Long codigo) {
        return darDeBaja(codigo, null);
    }

    public Colaborador darDeBaja(Long codigo, String actor) {
        Colaborador colaborador = buscarPorId(codigo);
        colaborador.setEstado(EstadoUsuario.ELIMINADO);
        Colaborador guardado = colaboradorDAO.saveAndFlush(colaborador);
        RegistroAuditoria.registrar("ELIMINAR", "COLABORADOR", codigo, actor,
                "baja-logica; ponencias y talleres conservados");
        return guardado;
    }

    /** Quita la suspensión de un colaborador, conservando sus asignaciones. */
    public Colaborador reactivar(Long codigo, String actor) {
        Colaborador colaborador = buscarPorId(codigo);
        if (colaborador.getEstado() == EstadoUsuario.ELIMINADO) {
            throw new IllegalStateException("No se puede reactivar un colaborador dado de baja");
        }
        if (colaborador.getEstado() == EstadoUsuario.ACTIVO) {
            return colaborador;
        }
        colaborador.setEstado(EstadoUsuario.ACTIVO);
        Colaborador guardado = colaboradorDAO.saveAndFlush(colaborador);
        RegistroAuditoria.registrar("REACTIVAR", "COLABORADOR", codigo, actor,
                "estado=ACTIVO; ponencias y talleres conservados");
        return guardado;
    }

    public List<Colaborador> listarPonentes() {
        return colaboradorDAO.findByTipoColaboradorAndEstado(RolUsuario.PONENTE, EstadoUsuario.ACTIVO);
    }

    public List<Colaborador> listarInstructores() {
        return colaboradorDAO.findByTipoColaboradorAndEstado(RolUsuario.INSTRUCTOR, EstadoUsuario.ACTIVO);
    }

    public Colaborador actualizarColaborador(Colaborador colaborador) {
        return actualizarColaborador(colaborador.getCodigo(), colaborador);
    }

    private void validarRolColaborador(Colaborador colaborador) {
        RolUsuario tipo = colaborador.getTipoColaborador();
        if (tipo != RolUsuario.COLABORADOR && tipo != RolUsuario.INSTRUCTOR && tipo != RolUsuario.PONENTE) {
            throw new IllegalArgumentException("El tipo de colaborador no es válido");
        }
        if (colaborador.getRol() != tipo) {
            throw new IllegalArgumentException("El rol y el tipo de colaborador deben coincidir");
        }
    }

    private void validarUnicidad(Colaborador colaborador, Long codigoActual) {
        usuarioDAO.findByCorreoIgnoreCase(colaborador.getCorreo()).ifPresent(otro -> {
            if (!Objects.equals(otro.getCodigo(), codigoActual)) {
                throw new IllegalArgumentException("Ya existe un usuario con ese correo");
            }
        });
        usuarioDAO.findByIdentificacion(colaborador.getIdentificacion()).ifPresent(otro -> {
            if (!Objects.equals(otro.getCodigo(), codigoActual)) {
                throw new IllegalArgumentException("Ya existe un usuario con esa identificación");
            }
        });
    }

    private boolean contiene(String valor, String texto) {
        return valor != null && valor.toLowerCase(Locale.ROOT).contains(texto);
    }
}
