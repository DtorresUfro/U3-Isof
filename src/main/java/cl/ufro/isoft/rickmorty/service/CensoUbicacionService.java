package cl.ufro.isoft.rickmorty.service;

import cl.ufro.isoft.rickmorty.api.RickMortyApiClient;
import cl.ufro.isoft.rickmorty.api.dto.RickMortyLocationDto;
import cl.ufro.isoft.rickmorty.dto.CensoUbicacionDto;
import java.net.URI;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

@Service
public class CensoUbicacionService {
    private final RickMortyApiClient cliente;

    public CensoUbicacionService(RickMortyApiClient cliente) {
        this.cliente = cliente;
    }

    public CensoUbicacionDto obtenerCenso(int id) {
        if (id <= 0) {
            throw new IllegalArgumentException("El ID de ubicación debe ser positivo.");
        }
        RickMortyLocationDto ubicacion;
        try {
            ubicacion = cliente.obtenerUbicacion(id);
        } catch (RestClientResponseException exception) {
            if (exception.getStatusCode().value() == 404) {
                throw new UbicacionNoEncontradaException(id, exception);
            }
            throw exception;
        }
        if (ubicacion.residents() == null) {
            throw new RestClientException("La ubicación no contiene la lista de residentes.");
        }
        List<Integer> ids = ubicacion.residents().stream()
                .map(this::extraerId).distinct().toList();
        var estados = new LinkedHashMap<String, Integer>();
        estados.put("Alive", 0);
        estados.put("Dead", 0);
        estados.put("unknown", 0);

        if (!ids.isEmpty()) {
            var pendientes = new HashSet<>(ids);
            for (var personaje : cliente.obtenerPersonajesPorIds(ids)) {
                if (!pendientes.remove(personaje.id()) || !estados.containsKey(personaje.status())) {
                    throw new RestClientException("La API devolvió residentes o estados inconsistentes.");
                }
                estados.compute(personaje.status(), (estado, cantidad) -> cantidad + 1);
            }
            if (!pendientes.isEmpty()) {
                throw new RestClientException("La API no devolvió todos los residentes solicitados.");
            }
        }
        return new CensoUbicacionDto(ubicacion.id(), ubicacion.name(), ubicacion.type(),
                ubicacion.dimension(), ids.size(), estados);
    }

    private int extraerId(String referencia) {
        try {
            String ruta = URI.create(referencia).getPath();
            if (ruta == null || !ruta.matches(".*/character/[1-9][0-9]*")) {
                throw new IllegalArgumentException("Referencia de personaje inválida.");
            }
            return Integer.parseInt(ruta.substring(ruta.lastIndexOf('/') + 1));
        } catch (IllegalArgumentException | NullPointerException exception) {
            throw new RestClientException("La API devolvió una referencia de residente inválida.", exception);
        }
    }
}
