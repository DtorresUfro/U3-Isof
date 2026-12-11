package cl.ufro.isoft.rickmorty.dto;

public record SeasonEpisodeResponseDto(
        String codigo,
        String nombre,
        String fecha_emision,
        int total_personajes) {
}
