package cl.ufro.isoft.rickmorty.controller;

import cl.ufro.isoft.rickmorty.dto.PersonajePerdidoDto;
import cl.ufro.isoft.rickmorty.service.PersonajesPerdidosService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class PersonajesPerdidosController {

    private final PersonajesPerdidosService servicio;

    public PersonajesPerdidosController(PersonajesPerdidosService servicio) {
        this.servicio = servicio;
    }

    @GetMapping("/characters/lost")
    public List<PersonajePerdidoDto> obtenerPerdidos() {
        return servicio.obtenerPerdidos();
    }
}
