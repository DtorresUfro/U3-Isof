package cl.ufro.isoft.rickmorty.api.dto;

import java.util.List;

/** Campos del episodio; air_date conserva el nombre JSON de la API. */
public record RickMortyEpisodeDto(
        String episode,
        String name,
        String air_date,
        List<String> characters) {
}
