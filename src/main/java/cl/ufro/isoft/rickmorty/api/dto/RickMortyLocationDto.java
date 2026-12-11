package cl.ufro.isoft.rickmorty.api.dto;

import java.util.List;

/** Campos de ubicación y referencias URL de sus residentes. */
public record RickMortyLocationDto(
        Integer id,
        String name,
        String type,
        String dimension,
        List<String> residents) {
}
