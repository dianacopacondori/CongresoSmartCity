package com.congreso.modelo;

import com.congreso.modelo.enums.EstadoFotocheck;
import com.congreso.modelo.enums.RolUsuario;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.security.SecureRandom;
import java.time.LocalDate;

/**
 * Entidad que representa el fotocheck digital del participante.
 *
 * @author Equipo de Desarrollo
 * @version 1.0.0
 */
@Entity
@Table(name = "fotochecks")
public class Fotocheck {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long codigo;

    /** Código público opaco; el ID numérico sigue siendo la clave interna. */
    @NotBlank(message = "El código público es obligatorio")
    @Size(min = 16, max = 16)
    @Column(name = "codigo_publico", nullable = false, unique = true, length = 16)
    private String codigoPublico;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "codigo_usuario", nullable = false, unique = true)
    private Usuario usuario;

    @NotBlank(message = "Los nombres son obligatorios")
    @Size(max = 100)
    @Column(nullable = false)
    private String nombres;

    @NotBlank(message = "Los apellidos son obligatorios")
    @Size(max = 100)
    @Column(nullable = false)
    private String apellidos;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_usuario", nullable = false)
    private RolUsuario tipoUsuario;

    @Column(name = "fecha_emision", nullable = false)
    private LocalDate fechaEmision;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private EstadoFotocheck estado;

    private static final char[] ALFABETO = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789".toCharArray();
    private static final int LONGITUD_CODIGO = 16;
    private static final SecureRandom AZAR = new SecureRandom();

    public Fotocheck() {
        this.fechaEmision = LocalDate.now();
        this.estado = EstadoFotocheck.EMITIDO;
        this.codigoPublico = generarCodigoPublico();
    }

    public Fotocheck(Usuario usuario) {
        this();
        this.usuario = usuario;
        this.nombres = usuario.getNombres();
        this.apellidos = usuario.getApellidos();
        this.tipoUsuario = usuario.getRol();
    }

    /** Genera el token si una credencial antigua lo tiene vacío. */
    @PrePersist
    public void asegurarCodigoPublico() {
        if (this.codigoPublico == null || this.codigoPublico.isBlank()) {
            this.codigoPublico = generarCodigoPublico();
        }
    }

    /** 16 caracteres A-Z/2-9 sin letras ni dígitos ambiguos y con al menos una letra. */
    public static String generarCodigoPublico() {
        char[] codigo = new char[LONGITUD_CODIGO];
        boolean tieneLetra = false;
        for (int i = 0; i < LONGITUD_CODIGO; i++) {
            char caracter = ALFABETO[AZAR.nextInt(ALFABETO.length)];
            codigo[i] = caracter;
            tieneLetra = tieneLetra || Character.isLetter(caracter);
        }
        if (!tieneLetra) {
            codigo[0] = ALFABETO[AZAR.nextInt(24)]; // primeras 24 posiciones son letras
        }
        return new String(codigo);
    }

    // Getters y Setters
    public Long getCodigo() { return codigo; }
    public void setCodigo(Long codigo) { this.codigo = codigo; }

    public String getCodigoPublico() { return codigoPublico; }
    public void setCodigoPublico(String codigoPublico) { this.codigoPublico = codigoPublico; }

    public Usuario getUsuario() { return usuario; }
    public void setUsuario(Usuario usuario) { this.usuario = usuario; }

    public String getNombres() { return nombres; }
    public void setNombres(String nombres) { this.nombres = nombres; }

    public String getApellidos() { return apellidos; }
    public void setApellidos(String apellidos) { this.apellidos = apellidos; }

    public RolUsuario getTipoUsuario() { return tipoUsuario; }
    public void setTipoUsuario(RolUsuario tipoUsuario) { this.tipoUsuario = tipoUsuario; }

    public LocalDate getFechaEmision() { return fechaEmision; }
    public void setFechaEmision(LocalDate fechaEmision) { this.fechaEmision = fechaEmision; }

    public EstadoFotocheck getEstado() { return estado; }
    public void setEstado(EstadoFotocheck estado) { this.estado = estado; }
}