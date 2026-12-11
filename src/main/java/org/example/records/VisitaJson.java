package org.example.records;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Visita tal y como viene en mascotas.json (se ignora su "id").
 *
 * @param fecha   fecha de la visita (yyyy-MM-dd)
 * @param motivo  motivo de la visita
 * @param importe importe cobrado
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record VisitaJson(
        LocalDate fecha,
        String motivo,
        BigDecimal importe) {
}
