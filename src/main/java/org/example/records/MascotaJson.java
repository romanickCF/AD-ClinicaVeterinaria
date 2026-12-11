package org.example.records;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.time.LocalDate;
import java.util.List;

/**
 * Mascota tal y como viene en mascotas.json.
 * Se ignora el campo "id" del JSON: el id lo genera la base de datos al importar.
 *
 * @param nombre          nombre de la mascota
 * @param especie         especie (Perro, Gato...)
 * @param fechaNacimiento fecha de nacimiento (yyyy-MM-dd)
 * @param nombreDueno     nombre del dueño
 * @param telefonoDueno   teléfono del dueño
 * @param ultimaVisita    fecha de la última visita (puede ser null)
 * @param visitas         historial de visitas (puede estar vacío)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record MascotaJson(
        String nombre,
        String especie,
        LocalDate fechaNacimiento,
        String nombreDueno,
        String telefonoDueno,
        LocalDate ultimaVisita,
        List<VisitaJson> visitas) {
}
