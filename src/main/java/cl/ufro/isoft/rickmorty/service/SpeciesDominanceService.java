package cl.ufro.isoft.rickmorty.service;

import cl.ufro.isoft.rickmorty.api.RickMortyApiClient;
import cl.ufro.isoft.rickmorty.api.dto.RickMortyCharacterDto;
import cl.ufro.isoft.rickmorty.dto.MostFrequentCharacterDto;
import cl.ufro.isoft.rickmorty.dto.SpeciesDominanceResponseDto;
import java.util.Comparator;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class SpeciesDominanceService {

    private final RickMortyApiClient rickMortyApiClient;

    public SpeciesDominanceService(RickMortyApiClient rickMortyApiClient) {
        this.rickMortyApiClient = rickMortyApiClient;
    }

    public SpeciesDominanceResponseDto calcularDominancia(String especie) {
        List<RickMortyCharacterDto> personajes = rickMortyApiClient.buscarPersonajes(especie, null);

        RickMortyCharacterDto masFrecuente = personajes.stream()
                .min(Comparator.comparingInt(SpeciesDominanceService::contarEpisodios)
                        .reversed()
                        .thenComparingInt(personaje -> personaje.id() == null
                                ? Integer.MAX_VALUE
                                : personaje.id()))
                .orElse(null);

        if (masFrecuente == null) {
            return new SpeciesDominanceResponseDto(especie, 0, null);
        }

        return new SpeciesDominanceResponseDto(
                especie,
                personajes.size(),
                new MostFrequentCharacterDto(
                        masFrecuente.id(),
                        masFrecuente.name(),
                        contarEpisodios(masFrecuente)));
    }

    private static int contarEpisodios(RickMortyCharacterDto personaje) {
        return personaje.episode() == null ? 0 : personaje.episode().size();
    }
}
