package com.congreso.controlador;

import com.congreso.modelo.Asistente;
import com.congreso.modelo.Usuario;
import com.congreso.modelo.enums.RolUsuario;
import com.congreso.servicio.DatoRegistroInvalidoException;
import com.congreso.servicio.UsuarioServicio;
import com.congreso.util.CatalogoTelefonico;
import com.congreso.validacion.Registro;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.validation.BindingResult;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.dao.DataIntegrityViolationException;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;

/**
 * Controlador para la gestión de usuarios.
 * Maneja las peticiones HTTP relacionadas con registro, login y gestión de usuarios.
 *
 * @author cvdiana
 * @version 1.0.0
 */
@Controller
@RequestMapping("/usuarios")
public class UsuarioServlet {

    private final UsuarioServicio usuarioServicio;
    @Autowired
    public UsuarioServlet(UsuarioServicio usuarioServicio) {
        this.usuarioServicio = usuarioServicio;
    }

    @InitBinder("usuario")
    public void configurarRegistro(WebDataBinder binder) {
        binder.setAllowedFields("nombres", "apellidos", "identificacion", "edad", "correo",
                "telefono", "paisTelefono", "contrasena", "procedencia", "ocupacion",
                "universidad", "empresa", "modalidadPagoPreferida");
    }

    /** Catálogo de América Latina con indicativo y longitud nacional, disponible en GET y POST. */
    @ModelAttribute("paisesTelefono")
    public List<CatalogoTelefonico.PaisTelefono> paisesTelefono() {
        return CatalogoTelefonico.todos();
    }

    /**
     * Muestra la página de registro.
     *
     * @param model el modelo para la vista
     * @return el nombre de la vista de registro
     */
    @GetMapping("/registro")
    public String mostrarRegistro(Model model) {
        if (!model.containsAttribute("usuario")) {
            model.addAttribute("usuario", new Asistente());
        }
        return "registro";
    }

    /**
     * Procesa el registro de un nuevo usuario.
     *
     * @param usuario el usuario a registrar
     * @param redirectAttributes atributos para redirección
     * @return redirección a la página de login
     */
    @PostMapping("/registro")
    public String procesarRegistro(@Validated(Registro.class) @ModelAttribute("usuario") Asistente usuario,
                                   BindingResult errores,
                                   Model model,
                                   RedirectAttributes redirectAttributes) {
        // BCrypt admite como máximo 72 bytes; @Size sólo cuenta caracteres.
        if (usuario.getContrasena() != null && !errores.hasFieldErrors("contrasena")
                && usuario.getContrasena().getBytes(StandardCharsets.UTF_8).length > 72) {
            errores.rejectValue("contrasena", "Size", "La contraseña no puede exceder 72 bytes");
        }
        validarTelefono(usuario, errores);

        if (errores.hasErrors()) {
            // M09: conservar campos no secretos y mostrar un mensaje por cada error.
            return volverAlRegistro(usuario);
        }
        normalizarTelefono(usuario);
        try {
            usuario.setCodigo(null);
            usuario.setRol(RolUsuario.ASISTENTE);
            usuarioServicio.registrarUsuario(usuario);
            redirectAttributes.addFlashAttribute("mensaje", "Registro exitoso. Por favor inicie sesión.");
            return "redirect:/usuarios/login";
        } catch (DatoRegistroInvalidoException e) {
            // Los errores del servicio se asocian al campo para mostrarlos en su etiqueta.
            errores.rejectValue(e.getCampo(), "Registro.datoInvalido", e.getMessage());
            return volverAlRegistro(usuario);
        } catch (IllegalArgumentException e) {
            usuario.setContrasena(null);
            model.addAttribute("error", e.getMessage());
            return "registro";
        } catch (DataIntegrityViolationException e) {
            usuario.setContrasena(null);
            model.addAttribute("error",
                    "No se pudo guardar el registro. Verifica que el correo y el DNI no estén ya registrados.");
            return "registro";
        }
    }

    /** Nunca devuelve la contraseña al formulario tras un error. */
    private String volverAlRegistro(Asistente usuario) {
        usuario.setContrasena(null);
        return "registro";
    }

    /**
     * Valida el teléfono contra el país seleccionado. El número se introduce sin
     * indicativo y sin el cero inicial; la longitud admitida depende del país.
     */
    private void validarTelefono(Asistente usuario, BindingResult errores) {
        String numero = usuario.getTelefono();
        boolean tieneNumero = numero != null && !numero.isBlank();
        boolean tienePais = usuario.getPaisTelefono() != null && !usuario.getPaisTelefono().isBlank();

        if (!tieneNumero && !tienePais) {
            return; // El teléfono es opcional.
        }
        if (!tieneNumero) {
            errores.rejectValue("telefono", "NotBlank", "Indica el número de teléfono");
            return;
        }
        if (!numero.matches("[0-9\\s()+-]+")) {
            errores.rejectValue("telefono", "Pattern",
                    "El teléfono sólo admite dígitos, espacios, guiones, paréntesis y el signo +");
            return;
        }

        Optional<CatalogoTelefonico.PaisTelefono> pais = CatalogoTelefonico.buscar(usuario.getPaisTelefono());
        if (pais.isEmpty()) {
            errores.rejectValue("paisTelefono", "NotBlank", "Selecciona el país del teléfono");
            return;
        }

        CatalogoTelefonico.PaisTelefono datosPais = pais.get();
        String digitos = extraerDigitos(numero, datosPais);
        int longitudIndicativo = datosPais.getIndicativo().length() - 1;

        if (digitos.length() < datosPais.getMinDigitos() || digitos.length() > datosPais.getMaxDigitos()) {
            errores.rejectValue("telefono", "Size",
                    "El teléfono debe tener entre " + datosPais.getMinDigitos() + " y "
                            + datosPais.getMaxDigitos() + " dígitos para " + datosPais.getNombre()
                            + " (sin indicativo ni el 0 inicial)");
        } else if (longitudIndicativo + digitos.length() > 15) {
            errores.rejectValue("telefono", "Size",
                    "El número internacional no puede superar los 15 dígitos");
        }
    }

    /** Guarda el teléfono normalizado en formato E.164 (+indicativo y dígitos). */
    private void normalizarTelefono(Asistente usuario) {
        if (usuario.getTelefono() == null || usuario.getTelefono().isBlank()) {
            return;
        }
        CatalogoTelefonico.buscar(usuario.getPaisTelefono()).ifPresent(pais ->
                usuario.setTelefono(pais.getIndicativo() + extraerDigitos(usuario.getTelefono(), pais)));
    }

    /** Extrae los dígitos nacionales, evitando duplicar el indicativo si el usuario lo escribió. */
    private String extraerDigitos(String numero, CatalogoTelefonico.PaisTelefono pais) {
        String digitos = numero.replaceAll("\\D", "");
        String indicativo = pais.getIndicativo().substring(1);
        if (digitos.startsWith(indicativo) && digitos.length() > indicativo.length()) {
            digitos = digitos.substring(indicativo.length());
        }
        return digitos;
    }

    /**
     * Muestra la página de login.
     *
     * @return el nombre de la vista de login
     */
    @GetMapping("/login")
    public String mostrarLogin(@RequestParam(required = false) String error,
                               @RequestParam(required = false) String logout, Model model) {
        if (error != null) model.addAttribute("error", "Credenciales incorrectas o cuenta suspendida");
        if (logout != null) model.addAttribute("mensaje", "Sesión cerrada correctamente");
        return "login";
    }

    /**
     * Muestra el dashboard del usuario.
     *
     * @param session la sesión HTTP
     * @param model el modelo para la vista
     * @return el nombre de la vista del dashboard
     */
    @GetMapping("/dashboard")
    public String mostrarDashboard(HttpSession session, Model model) {
        Usuario usuario = (Usuario) session.getAttribute("usuario");

        if (usuario == null) {
            return "redirect:/usuarios/login";
        }

        return usuario.getRol() == RolUsuario.ADMINISTRADOR
                ? "redirect:/admin/dashboard" : usuario.getRol() == RolUsuario.ASISTENTE
                ? "redirect:/dashboard-asistente" : "redirect:/";
    }
}
