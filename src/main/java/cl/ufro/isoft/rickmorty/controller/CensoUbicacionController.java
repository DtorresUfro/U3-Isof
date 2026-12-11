package cl.ufro.isoft.rickmorty.controller;

import cl.ufro.isoft.rickmorty.dto.CensoUbicacionDto;
import cl.ufro.isoft.rickmorty.service.CensoUbicacionService;
import cl.ufro.isoft.rickmorty.service.UbicacionNoEncontradaException;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestClientException;

@RestController
public class CensoUbicacionController {
    private final CensoUbicacionService servicio;

    public CensoUbicacionController(CensoUbicacionService servicio) {
        this.servicio = servicio;
    }

    @GetMapping("/locations/{id}/census")
    public CensoUbicacionDto obtenerCenso(@PathVariable int id) {
        return servicio.obtenerCenso(id);
    }

    @ExceptionHandler(UbicacionNoEncontradaException.class)
    public ResponseEntity<Map<String, String>> ubicacionNoEncontrada(UbicacionNoEncontradaException exception) {
        return ResponseEntity.status(404).body(Map.of("error", exception.getMessage()));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> idInvalido(IllegalArgumentException exception) {
        return ResponseEntity.badRequest().body(Map.of("error", exception.getMessage()));
    }

    @ExceptionHandler(RestClientException.class)
    public ResponseEntity<Map<String, String>> falloApi() {
        return ResponseEntity.status(502).body(Map.of("error", "No se pudo obtener el censo desde Rick and Morty API"));
    }
}
