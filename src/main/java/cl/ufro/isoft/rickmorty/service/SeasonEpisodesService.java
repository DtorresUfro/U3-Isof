package cl.ufro.isoft.rickmorty.service;

import cl.ufro.isoft.rickmorty.api.RickMortyApiClient;
import cl.ufro.isoft.rickmorty.api.dto.RickMortyEpisodeDto;
import cl.ufro.isoft.rickmorty.dto.SeasonEpisodeResponseDto;
import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Service;

@Service
public class SeasonEpisodesService {

    private final RickMortyApiClient rickMortyApiClient;

    public SeasonEpisodesService(RickMortyApiClient rickMortyApiClient) {
        this.rickMortyApiClient = rickMortyApiClient;
    }

    public List<SeasonEpisodeResponseDto> listarPorTemporada(int season) {
        String prefix = String.format(Locale.ROOT, "S%02dE", season);

        return rickMortyApiClient.listarEpisodios().stream()
                .filter(episodio -> episodio.episode() != null && episodio.episode().startsWith(prefix))
                .map(this::toResponse)
                .toList();
    }

    private SeasonEpisodeResponseDto toResponse(RickMortyEpisodeDto episodio) {
        int totalPersonajes = episodio.characters() == null ? 0 : episodio.characters().size();
        return new SeasonEpisodeResponseDto(
                episodio.episode(),
                episodio.name(),
                episodio.air_date(),
                totalPersonajes);
    }
}
