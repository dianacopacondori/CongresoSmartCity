package com.congreso.controlador;

import com.congreso.dao.AsistenteDAO;
import com.congreso.modelo.Actividad;
import com.congreso.modelo.Asistente;
import com.congreso.modelo.Inscripcion;
import com.congreso.modelo.Usuario;
import com.congreso.servicio.InscripcionServicio;
import com.congreso.servicio.PagoServicio;
import com.congreso.dto.EstadoParticipacion;
import com.congreso.dto.DiaAgenda;
import com.congreso.modelo.enums.RolUsuario;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;
import java.security.Principal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Controlador para la gestión de inscripciones al congreso.
 *
 * @author Equipo de Desarrollo
 * @version 1.0.0
 */
@Controller
@RequestMapping("/inscripciones")
public class InscripcionServlet {

    private final InscripcionServicio inscripcionServicio;
    private final AsistenteDAO asistenteDAO;
    private final PagoServicio pagoServicio;

    @Autowired
    public InscripcionServlet(InscripcionServicio inscripcionServicio,
                              AsistenteDAO asistenteDAO, PagoServicio pagoServicio) {
        this.inscripcionServicio = inscripcionServicio;
        this.asistenteDAO = asistenteDAO;
        this.pagoServicio = pagoServicio;
    }

    /**
     * Muestra el formulario de inscripción al congreso.
     */
    @GetMapping("/nueva")
    public String mostrarFormularioInscripcion(HttpSession session, Model model) {
        Usuario usuario = (Usuario) session.getAttribute("usuario");
        if (usuario == null) {
            return "redirect:/usuarios/login";
        }
        model.addAttribute("usuario", usuario);
        return "inscripcion-formulario";
    }

    /**
     * Procesa la creación de una nueva inscripción al congreso.
     */
    @PostMapping("/nueva")
    public String crearInscripcion(@RequestParam String tipo,
                                   HttpSession session,
                                   RedirectAttributes redirectAttributes) {
        try {
            Usuario usuario = (Usuario) session.getAttribute("usuario");
            if (usuario == null) {
                redirectAttributes.addFlashAttribute("error", "Debe iniciar sesión para inscribirse");
                return "redirect:/usuarios/login";
            }

            // Buscar el Asistente correspondiente al usuario de la sesión
            Asistente asistente = asistenteDAO.findById(usuario.getCodigo())
                    .orElseThrow(() -> new IllegalArgumentException("No se encontró el asistente"));

            // Llamar al método real del servicio
            Inscripcion inscripcion = inscripcionServicio.crearInscripcion(asistente, tipo);

            redirectAttributes.addFlashAttribute("mensaje",
                    "Inscripción creada exitosamente. Código: " + inscripcion.getCodigo());
            return "redirect:/inscripciones/confirmacion";
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
            return "redirect:/inscripciones/nueva";
        }
    }

    /**
     * Muestra la confirmación de inscripción.
     */
    @GetMapping("/confirmacion")
    public String mostrarConfirmacion(Principal principal, Model model) {
        EstadoParticipacion estado = pagoServicio.estadoParticipacion(principal.getName());
        model.addAttribute("pasoSiguiente", estado.paso().name());
        return "inscripcion-confirmacion";
    }

    /**
     * Muestra la agenda personalizada del asistente logueado.
     */
    @GetMapping("/mi-agenda")
    public String consultarMiAgenda(Principal principal,
                                    @RequestParam(required = false) String vista,
                                    @RequestParam(required = false) String mes,
                                    Model model) {
        Asistente asistente = asistenteDAO.findByCorreo(principal.getName())
                .filter(a -> a.estaActivo() && a.getRol() == RolUsuario.ASISTENTE)
                .orElseThrow(() -> new org.springframework.security.access.AccessDeniedException(
                        "Solo el asistente autenticado puede consultar su agenda"));
        List<Actividad> agenda = inscripcionServicio.obtenerAgendaPersonalizada(asistente.getCodigo());
        model.addAttribute("actividades", agenda);
        YearMonth predeterminado = agenda.stream().map(Actividad::getFecha)
                .filter(fecha -> !fecha.isBefore(LocalDate.now()))
                .findFirst().or(() -> agenda.stream().map(Actividad::getFecha).reduce((a, b) -> b))
                .map(YearMonth::from).orElse(YearMonth.now());
        YearMonth seleccionado = mesAgenda(mes, predeterminado);
        model.addAttribute("mesAgenda", seleccionado.toString());
        model.addAttribute("mesAnterior", seleccionado.getYear() > 1900 ? seleccionado.minusMonths(1).toString() : null);
        model.addAttribute("mesSiguiente", seleccionado.getYear() < 2100 ? seleccionado.plusMonths(1).toString() : null);
        model.addAttribute("nombreMes", seleccionado.format(DateTimeFormatter.ofPattern("LLLL yyyy", new Locale("es", "PE"))));
        model.addAttribute("vistaCalendario", "calendario".equals(vista));
        model.addAttribute("hayActividadesMes", agenda.stream()
                .anyMatch(act -> YearMonth.from(act.getFecha()).equals(seleccionado)));
        model.addAttribute("semanasAgenda", semanasAgenda(seleccionado, agenda));
        return "agenda-personalizada";
    }

    private YearMonth mesAgenda(String mes, YearMonth predeterminado) {
        if (mes == null || !mes.matches("\\d{4}-(0[1-9]|1[0-2])")) return predeterminado;
        try {
            YearMonth elegido = YearMonth.parse(mes);
            return elegido.getYear() >= 1900 && elegido.getYear() <= 2100 ? elegido : predeterminado;
        } catch (DateTimeParseException ex) {
            return predeterminado;
        }
    }

    private List<List<DiaAgenda>> semanasAgenda(YearMonth mes, List<Actividad> agenda) {
        Map<LocalDate, List<Actividad>> porFecha = agenda.stream()
                .filter(act -> YearMonth.from(act.getFecha()).equals(mes))
                .collect(Collectors.groupingBy(Actividad::getFecha));
        int huecosIniciales = mes.atDay(1).getDayOfWeek().getValue() - 1;
        int totalCeldas = ((huecosIniciales + mes.lengthOfMonth() + 6) / 7) * 7;
        List<List<DiaAgenda>> semanas = new ArrayList<>();
        for (int i = 0; i < totalCeldas; i += 7) {
            List<DiaAgenda> semana = new ArrayList<>();
            for (int dia = i; dia < i + 7; dia++) {
                int numero = dia - huecosIniciales + 1;
                LocalDate fecha = numero >= 1 && numero <= mes.lengthOfMonth() ? mes.atDay(numero) : null;
                semana.add(new DiaAgenda(fecha, fecha == null ? List.of() : porFecha.getOrDefault(fecha, List.of())));
            }
            semanas.add(semana);
        }
        return semanas;
    }

    /**
     * Agrega una actividad únicamente a una inscripción del asistente autenticado.
     */
    @PostMapping("/agregar-actividad")
    public String agregarActividad(@RequestParam Long codigoInscripcion,
                                    @RequestParam Long codigoActividad,
                                    Principal principal,
                                    RedirectAttributes redirectAttributes) {
        try {
            inscripcionServicio.inscribirActividad(principal.getName(), codigoInscripcion, codigoActividad);
            redirectAttributes.addFlashAttribute("mensaje", "Actividad agregada a tu agenda");
        } catch (IllegalArgumentException | IllegalStateException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/inscripciones/mi-agenda";
    }

    /**
     * Lista todas las inscripciones (admin).
     * Usa findAll() del DAO directamente.
     */
    @GetMapping("/admin/listar")
    public String listarInscripciones(Model model) {
        List<Inscripcion> inscripciones = inscripcionServicio.listarTodasLasInscripciones();
        model.addAttribute("inscripciones", inscripciones);
        return "admin/inscripciones-lista";
    }

    /**
     * Confirma una inscripción (admin o asistente).
     */
    @PostMapping("/confirmar/{codigo}")
    public String confirmarInscripcion(@PathVariable Long codigo,
                                       RedirectAttributes redirectAttributes) {
        try {
            inscripcionServicio.confirmarInscripcion(codigo);
            redirectAttributes.addFlashAttribute("mensaje", "Inscripción confirmada");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/inscripciones/admin/listar";
    }

    /**
     * Cancela una inscripción (admin), con POST y CSRF. Libera cupos y conserva el historial.
     */
    @PostMapping("/admin/eliminar/{codigo}")
    public String cancelarInscripcion(@PathVariable Long codigo, Principal principal,
                                      RedirectAttributes redirectAttributes) {
        try {
            inscripcionServicio.cancelarInscripcion(codigo, principal == null ? null : principal.getName());
            redirectAttributes.addFlashAttribute("mensaje", "Inscripción cancelada y cupos liberados");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/inscripciones/admin/listar";
    }
}
