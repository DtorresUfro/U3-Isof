package cl.ufro.isoft.rickmorty.dto;

public record SpeciesDominanceResponseDto(
        String especie,
        int total_personajes,
        MostFrequentCharacterDto personaje_mas_frecuente) {
}
