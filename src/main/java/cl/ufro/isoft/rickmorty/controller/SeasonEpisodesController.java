package cl.ufro.isoft.rickmorty.controller;

import cl.ufro.isoft.rickmorty.dto.SeasonEpisodeResponseDto;
import cl.ufro.isoft.rickmorty.dto.SeasonNotFoundResponseDto;
import cl.ufro.isoft.rickmorty.service.SeasonEpisodesService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class SeasonEpisodesController {

    private final SeasonEpisodesService seasonEpisodesService;

    public SeasonEpisodesController(SeasonEpisodesService seasonEpisodesService) {
        this.seasonEpisodesService = seasonEpisodesService;
    }

    @GetMapping("/episodes/season/{season}")
    public ResponseEntity<?> getEpisodesForSeason(@PathVariable("season") int season) {
        if (season < 1 || season > 5) {
            String error = "Temporada '" + season
                    + "' no encontrada. Temporadas válidas: 1, 2, 3, 4, 5";
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(new SeasonNotFoundResponseDto(error));
        }

        return ResponseEntity.ok(seasonEpisodesService.listarPorTemporada(season));
    }
}
