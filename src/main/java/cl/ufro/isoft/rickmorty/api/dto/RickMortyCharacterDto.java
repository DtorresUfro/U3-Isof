package cl.ufro.isoft.rickmorty.api.dto;

import java.util.List;

/** Campos del personaje necesarios para los desafíos de la prueba. */
public record RickMortyCharacterDto(
        Integer id,
        String name,
        String status,
        String species,
        String gender,
        RickMortyReferenceDto location,
        List<String> episode) {
}
