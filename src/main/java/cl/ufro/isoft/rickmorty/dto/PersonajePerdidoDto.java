package cl.ufro.isoft.rickmorty.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record PersonajePerdidoDto(
        Integer id,
        String nombre,
        String genero,
        @JsonProperty("ubicacion_actual") String ubicacionActual,
        int episodios) {
}
