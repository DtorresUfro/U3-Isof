package cl.ufro.isoft.rickmorty.service;

import cl.ufro.isoft.rickmorty.api.RickMortyApiClient;
import cl.ufro.isoft.rickmorty.api.dto.RickMortyCharacterDto;
import cl.ufro.isoft.rickmorty.dto.PersonajePerdidoDto;
import java.util.Comparator;
import java.util.List;
import java.util.stream.IntStream;
import org.springframework.stereotype.Service;

@Service
public class PersonajesPerdidosService {

    private static final List<Integer> IDS = IntStream.rangeClosed(1, 100).boxed().toList();
    private final RickMortyApiClient cliente;

    public PersonajesPerdidosService(RickMortyApiClient cliente) {
        this.cliente = cliente;
    }

    public List<PersonajePerdidoDto> obtenerPerdidos() {
        return cliente.obtenerPersonajesPorIds(IDS).stream()
                .filter(personaje -> personaje.id() >= 1 && personaje.id() <= 100)
                .filter(personaje -> "Alien".equals(personaje.species()))
                .filter(personaje -> "unknown".equals(personaje.status()))
                .sorted(Comparator.comparing(RickMortyCharacterDto::id))
                .map(personaje -> new PersonajePerdidoDto(
                        personaje.id(), personaje.name(), personaje.gender(),
                        personaje.location().name(), personaje.episode().size()))
                .toList();
    }
}
