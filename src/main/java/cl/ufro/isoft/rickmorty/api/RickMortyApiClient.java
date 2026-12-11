package cl.ufro.isoft.rickmorty.api;

import cl.ufro.isoft.rickmorty.api.dto.RickMortyApiPageDto;
import cl.ufro.isoft.rickmorty.api.dto.RickMortyCharacterDto;
import cl.ufro.isoft.rickmorty.api.dto.RickMortyEpisodeDto;
import cl.ufro.isoft.rickmorty.api.dto.RickMortyLocationDto;
import java.net.URI;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.util.UriComponentsBuilder;

/**
 * Cliente síncrono compartido para consultar Rick and Morty API.
 * Las reglas de cada desafío y las respuestas de la aplicación quedan fuera de esta clase.
 */
@Component
public class RickMortyApiClient {

    private static final int TAMANO_LOTE_IDS = 100;

    private static final ParameterizedTypeReference<RickMortyApiPageDto<RickMortyCharacterDto>> TIPO_PAGINA_PERSONAJES =
            new ParameterizedTypeReference<>() {};

    private static final ParameterizedTypeReference<RickMortyApiPageDto<RickMortyEpisodeDto>> TIPO_PAGINA_EPISODIOS =
            new ParameterizedTypeReference<>() {};

    private static final ParameterizedTypeReference<List<RickMortyCharacterDto>> TIPO_LISTA_PERSONAJES =
            new ParameterizedTypeReference<>() {};

    private final RestClient restClient;
    private final URI apiBaseUri;

    public RickMortyApiClient(
            @Value("${rickmorty.api.base-url:https://rickandmortyapi.com/api}") String apiBaseUrl) {
        this.apiBaseUri = normalizarUrlBase(apiBaseUrl);
        this.restClient = RestClient.create();
    }

    /**
     * Busca todos los personajes de una especie y, opcionalmente, de un estado.
     * La lista devuelta incluye los resultados de todas las páginas.
     */
    public List<RickMortyCharacterDto> buscarPersonajes(String especie, String estado) {
        if (especie == null || especie.isBlank()) {
            throw new IllegalArgumentException("La especie es obligatoria.");
        }

        String especieNormalizada = especie.trim();
        String estadoNormalizado = estado == null || estado.isBlank() ? null : estado.trim();

        var uriBuilder = UriComponentsBuilder.fromUri(apiBaseUri)
                .pathSegment("character")
                .queryParam("species", especieNormalizada);

        if (estadoNormalizado != null) {
            uriBuilder.queryParam("status", estadoNormalizado);
        }

        URI primeraPagina = uriBuilder.build().encode().toUri();
        return obtenerTodasLasPaginas(primeraPagina, TIPO_PAGINA_PERSONAJES, true);
    }

    /** Consulta una ubicación por ID. El 404 del upstream se propaga al consumidor. */
    public RickMortyLocationDto obtenerUbicacion(int id) {
        if (id <= 0) {
            throw new IllegalArgumentException("El ID de ubicación debe ser positivo.");
        }

        URI uri = apiBaseUri.resolve("location/" + id);
        RickMortyLocationDto ubicacion = obtener(uri, RickMortyLocationDto.class);
        if (ubicacion == null) {
            throw new RestClientException("Rick and Morty API devolvió una ubicación vacía.");
        }
        return ubicacion;
    }

    /**
     * Consulta personajes en lotes, normalizando respuestas de uno o varios IDs a una lista.
     * Un conjunto vacío no genera peticiones.
     */
    public List<RickMortyCharacterDto> obtenerPersonajesPorIds(Collection<Integer> ids) {
        if (ids == null || ids.isEmpty()) {
            return List.of();
        }

        List<Integer> idsUnicos = ids.stream()
                .map(this::validarIdPersonaje)
                .distinct()
                .toList();

        List<RickMortyCharacterDto> personajes = new ArrayList<>();
        for (int inicio = 0; inicio < idsUnicos.size(); inicio += TAMANO_LOTE_IDS) {
            int fin = Math.min(inicio + TAMANO_LOTE_IDS, idsUnicos.size());
            List<Integer> lote = idsUnicos.subList(inicio, fin);
            personajes.addAll(obtenerPersonajesDeLote(lote));
        }

        return List.copyOf(personajes);
    }

    /** Devuelve todos los episodios, siguiendo las páginas indicadas por la API. */
    public List<RickMortyEpisodeDto> listarEpisodios() {
        URI primeraPagina = apiBaseUri.resolve("episode");
        return obtenerTodasLasPaginas(primeraPagina, TIPO_PAGINA_EPISODIOS, false);
    }

    private List<RickMortyCharacterDto> obtenerPersonajesDeLote(List<Integer> ids) {
        String idsComoRuta = ids.stream()
                .map(String::valueOf)
                .collect(Collectors.joining(","));
        URI uri = apiBaseUri.resolve("character/" + idsComoRuta);

        if (ids.size() == 1) {
            RickMortyCharacterDto personaje = obtener(uri, RickMortyCharacterDto.class);
            if (personaje == null) {
                throw new RestClientException("Rick and Morty API devolvió un personaje vacío.");
            }
            return List.of(personaje);
        }

        List<RickMortyCharacterDto> respuesta = obtener(uri, TIPO_LISTA_PERSONAJES);
        if (respuesta == null) {
            throw new RestClientException("Rick and Morty API devolvió una lista de personajes vacía.");
        }
        return respuesta;
    }

    private <T> List<T> obtenerTodasLasPaginas(
            URI primeraPagina,
            ParameterizedTypeReference<RickMortyApiPageDto<T>> tipoPagina,
            boolean notFoundInicialSignificaListaVacia) {
        List<T> resultados = new ArrayList<>();
        Set<URI> paginasVisitadas = new HashSet<>();
        URI paginaActual = primeraPagina;
        boolean esPrimeraPagina = true;

        while (paginaActual != null) {
            URI paginaNormalizada = paginaActual.normalize();
            if (!paginasVisitadas.add(paginaNormalizada)) {
                throw new RestClientException("La API repitió una URL de paginación.");
            }

            RickMortyApiPageDto<T> pagina;
            try {
                pagina = obtener(paginaActual, tipoPagina);
            } catch (RestClientResponseException exception) {
                if (esPrimeraPagina
                        && notFoundInicialSignificaListaVacia
                        && exception.getStatusCode().value() == 404) {
                    return List.of();
                }
                throw exception;
            }

            if (pagina == null || pagina.info() == null || pagina.results() == null) {
                throw new RestClientException("La respuesta paginada de la API no contiene info o results.");
            }

            resultados.addAll(pagina.results());
            String siguiente = pagina.info().next();
            if (siguiente == null || siguiente.isBlank()) {
                paginaActual = null;
            } else {
                paginaActual = resolverSiguiente(siguiente);
            }

            esPrimeraPagina = false;
        }

        return List.copyOf(resultados);
    }

    private <T> T obtener(URI uri, Class<T> tipoRespuesta) {
        return restClient.get()
                .uri(uri)
                .accept(MediaType.APPLICATION_JSON)
                .retrieve()
                .body(tipoRespuesta);
    }

    private <T> T obtener(URI uri, ParameterizedTypeReference<T> tipoRespuesta) {
        return restClient.get()
                .uri(uri)
                .accept(MediaType.APPLICATION_JSON)
                .retrieve()
                .body(tipoRespuesta);
    }

    private URI resolverSiguiente(String siguiente) {
        URI uriSiguiente = URI.create(siguiente);
        return uriSiguiente.isAbsolute() ? uriSiguiente : apiBaseUri.resolve(uriSiguiente);
    }

    private Integer validarIdPersonaje(Integer id) {
        if (id == null || id <= 0) {
            throw new IllegalArgumentException("Los IDs de personaje deben ser positivos y no nulos.");
        }
        return id;
    }

    private static URI normalizarUrlBase(String apiBaseUrl) {
        if (apiBaseUrl == null || apiBaseUrl.isBlank()) {
            throw new IllegalArgumentException("La URL base de Rick and Morty API es obligatoria.");
        }

        String baseNormalizada = apiBaseUrl.trim();
        while (baseNormalizada.endsWith("/")) {
            baseNormalizada = baseNormalizada.substring(0, baseNormalizada.length() - 1);
        }

        URI uri = URI.create(baseNormalizada + "/");
        if (!uri.isAbsolute() || uri.getHost() == null) {
            throw new IllegalArgumentException("La URL base de Rick and Morty API no es válida.");
        }
        return uri;
    }
}
