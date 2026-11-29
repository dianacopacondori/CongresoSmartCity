package com.congreso.dto;

import com.congreso.modelo.Actividad;
import java.time.LocalDate;
import java.util.List;

/** Un día del mes; fecha nula representa una celda de relleno. */
public record DiaAgenda(LocalDate fecha, List<Actividad> actividades) {}
