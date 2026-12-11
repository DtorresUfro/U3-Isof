package cl.ufro.isoft.rickmorty;

import cl.ufro.isoft.rickmorty.api.RickMortyApiClient;
import cl.ufro.isoft.rickmorty.api.dto.RickMortyCharacterDto;
import cl.ufro.isoft.rickmorty.api.dto.RickMortyReferenceDto;
import cl.ufro.isoft.rickmorty.controller.PersonajesPerdidosController;
import cl.ufro.isoft.rickmorty.service.PersonajesPerdidosService;
import java.util.List;
import java.util.stream.IntStream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.client.RestClientException;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class PersonajesPerdidosTests {
    private RickMortyApiClient cliente;
    private PersonajesPerdidosService servicio;
    private MockMvc mvc;
    private final List<Integer> ids = IntStream.rangeClosed(1, 100).boxed().toList();

    @BeforeEach
    void preparar() {
        cliente = mock(RickMortyApiClient.class);
        servicio = new PersonajesPerdidosService(cliente);
        mvc = MockMvcBuilders.standaloneSetup(new PersonajesPerdidosController(servicio)).build();
    }

    @Test
    void filtraAmbasCondicionesYLimitesYDevuelveFormatoExactoOrdenado() throws Exception {
        when(cliente.obtenerPersonajesPorIds(ids)).thenReturn(List.of(
                personaje(100, "Alien", "unknown", "Male"),
                personaje(1, "Alien", "unknown", "Female"),
                personaje(50, "Alien", "Alive", "unknown"),
                personaje(51, "Human", "unknown", "Male"),
                personaje(0, "Alien", "unknown", "Male"),
                personaje(101, "Alien", "unknown", "Male")));

        mvc.perform(get("/characters/lost"))
                .andExpect(status().isOk())
                .andExpect(content().json("""
                        [
                          {"id":1,"nombre":"Personaje 1","genero":"Female",
                           "ubicacion_actual":"Citadel of Ricks","episodios":2},
                          {"id":100,"nombre":"Personaje 100","genero":"Male",
                           "ubicacion_actual":"Citadel of Ricks","episodios":2}
                        ]
                        """, org.springframework.test.json.JsonCompareMode.STRICT));
        verify(cliente).obtenerPersonajesPorIds(ids);
        verifyNoMoreInteractions(cliente);
    }

    @Test
    void devuelveArregloVacioCuandoNoHayPerdidos() throws Exception {
        when(cliente.obtenerPersonajesPorIds(ids)).thenReturn(List.of(
                personaje(1, "Human", "Alive", "Male")));
        mvc.perform(get("/characters/lost"))
                .andExpect(status().isOk()).andExpect(content().json("[]"));
    }

    @Test
    void devuelveArregloVacioSiClienteDevuelveListaVacia() throws Exception {
        when(cliente.obtenerPersonajesPorIds(ids)).thenReturn(List.of());
        mvc.perform(get("/characters/lost"))
                .andExpect(status().isOk()).andExpect(content().json("[]"));
    }

    @Test
    void noOcultaFallasDeLaApiComoResultadosVacios() {
        when(cliente.obtenerPersonajesPorIds(ids)).thenThrow(new RestClientException("API no disponible"));
        assertThrows(RestClientException.class, servicio::obtenerPerdidos);
    }

    @Test
    void rechazaPost() throws Exception {
        mvc.perform(post("/characters/lost")).andExpect(status().isMethodNotAllowed());
        verifyNoInteractions(cliente);
    }

    private RickMortyCharacterDto personaje(int id, String especie, String estado, String genero) {
        return new RickMortyCharacterDto(id, "Personaje " + id, estado, especie, genero,
                new RickMortyReferenceDto("Citadel of Ricks", "https://example.test/location/3"),
                List.of("https://example.test/episode/1", "https://example.test/episode/2"));
    }
}
