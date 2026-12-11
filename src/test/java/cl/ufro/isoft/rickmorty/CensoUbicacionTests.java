package cl.ufro.isoft.rickmorty;

import cl.ufro.isoft.rickmorty.api.RickMortyApiClient;
import cl.ufro.isoft.rickmorty.api.dto.RickMortyCharacterDto;
import cl.ufro.isoft.rickmorty.api.dto.RickMortyLocationDto;
import cl.ufro.isoft.rickmorty.controller.CensoUbicacionController;
import cl.ufro.isoft.rickmorty.service.CensoUbicacionService;
import java.util.List;
import java.util.stream.IntStream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClientException;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class CensoUbicacionTests {
    private RickMortyApiClient cliente;
    private MockMvc mvc;

    @BeforeEach
    void preparar() {
        cliente = mock(RickMortyApiClient.class);
        mvc = MockMvcBuilders.standaloneSetup(
                new CensoUbicacionController(new CensoUbicacionService(cliente))).build();
    }

    @Test
    void cuentaEstadosConRespuestaDesordenadaYFormatoExacto() throws Exception {
        when(cliente.obtenerUbicacion(3)).thenReturn(ubicacion(List.of(url(1), url(2), url(3), url(4))));
        when(cliente.obtenerPersonajesPorIds(List.of(1, 2, 3, 4))).thenReturn(List.of(
                personaje(4, "unknown"), personaje(2, "Dead"), personaje(1, "Alive"), personaje(3, "Alive")));
        mvc.perform(get("/locations/3/census")).andExpect(status().isOk())
                .andExpect(content().json("""
                        {"id":3,"nombre":"Citadel of Ricks","tipo":"Space station",
                         "dimension":"unknown","total_residentes":4,
                         "estado_residentes":{"Alive":2,"Dead":1,"unknown":1}}
                        """, JsonCompareMode.STRICT));
        verify(cliente).obtenerUbicacion(3);
        verify(cliente).obtenerPersonajesPorIds(List.of(1, 2, 3, 4));
        verifyNoMoreInteractions(cliente);
    }

    @Test
    void ubicacionVaciaNoConsultaPersonajes() throws Exception {
        when(cliente.obtenerUbicacion(3)).thenReturn(ubicacion(List.of()));
        mvc.perform(get("/locations/3/census")).andExpect(status().isOk())
                .andExpect(jsonPath("$.total_residentes").value(0))
                .andExpect(jsonPath("$.estado_residentes.Alive").value(0))
                .andExpect(jsonPath("$.estado_residentes.Dead").value(0))
                .andExpect(jsonPath("$.estado_residentes.unknown").value(0));
        verify(cliente).obtenerUbicacion(3);
        verifyNoMoreInteractions(cliente);
    }

    @Test
    void consultaUnResidenteUnaSolaVezAunqueReferenciaEsteDuplicada() throws Exception {
        when(cliente.obtenerUbicacion(3)).thenReturn(ubicacion(List.of(url(1), url(1))));
        when(cliente.obtenerPersonajesPorIds(List.of(1))).thenReturn(List.of(personaje(1, "Alive")));
        mvc.perform(get("/locations/3/census")).andExpect(status().isOk())
                .andExpect(jsonPath("$.total_residentes").value(1))
                .andExpect(jsonPath("$.estado_residentes.Alive").value(1));
        verify(cliente).obtenerPersonajesPorIds(List.of(1));
    }

    @Test
    void delegaTodosLosIdsAlClienteParaQueResuelvaLosLotes() throws Exception {
        var ids = IntStream.rangeClosed(1, 101).boxed().toList();
        when(cliente.obtenerUbicacion(3)).thenReturn(ubicacion(ids.stream().map(this::url).toList()));
        when(cliente.obtenerPersonajesPorIds(ids)).thenReturn(ids.stream().map(id -> personaje(id, "Alive")).toList());
        mvc.perform(get("/locations/3/census")).andExpect(status().isOk())
                .andExpect(jsonPath("$.total_residentes").value(101))
                .andExpect(jsonPath("$.estado_residentes.Alive").value(101));
        verify(cliente).obtenerPersonajesPorIds(ids);
    }

    @Test
    void ubicacionInexistenteDevuelve404ConMensajeExacto() throws Exception {
        when(cliente.obtenerUbicacion(999)).thenThrow(noEncontrado());
        mvc.perform(get("/locations/999/census")).andExpect(status().isNotFound())
                .andExpect(content().json("{\"error\":\"Ubicación '999' no encontrada\"}", JsonCompareMode.STRICT));
        verify(cliente).obtenerUbicacion(999);
        verifyNoMoreInteractions(cliente);
    }

    @Test
    void idInvalidoNoConsultaApi() throws Exception {
        for (String id : List.of("0", "-1", "abc")) {
            mvc.perform(get("/locations/" + id + "/census")).andExpect(status().isBadRequest());
        }
        verifyNoInteractions(cliente);
    }

    @Test
    void falloDeUbicacionNoSeConfundeCon404() throws Exception {
        when(cliente.obtenerUbicacion(3)).thenThrow(new RestClientException("Conexión fallida"));
        mvc.perform(get("/locations/3/census")).andExpect(status().isBadGateway());
    }

    @Test
    void residenteInexistenteNoSeConfundeConUbicacionInexistente() throws Exception {
        when(cliente.obtenerUbicacion(3)).thenReturn(ubicacion(List.of(url(1))));
        when(cliente.obtenerPersonajesPorIds(List.of(1))).thenThrow(noEncontrado());
        mvc.perform(get("/locations/3/census")).andExpect(status().isBadGateway());
    }

    @Test
    void respuestaIncompletaNoProduceCensoFalso() throws Exception {
        when(cliente.obtenerUbicacion(3)).thenReturn(ubicacion(List.of(url(1))));
        when(cliente.obtenerPersonajesPorIds(List.of(1))).thenReturn(List.of());
        mvc.perform(get("/locations/3/census")).andExpect(status().isBadGateway());
    }

    @Test
    void referenciaInvalidaNoProduceConteoCero() throws Exception {
        when(cliente.obtenerUbicacion(3)).thenReturn(ubicacion(List.of("no-es-un-personaje")));
        mvc.perform(get("/locations/3/census")).andExpect(status().isBadGateway());
        verify(cliente).obtenerUbicacion(3);
        verifyNoMoreInteractions(cliente);
    }

    @Test
    void rechazaPost() throws Exception {
        mvc.perform(post("/locations/3/census")).andExpect(status().isMethodNotAllowed());
        verifyNoInteractions(cliente);
    }

    private String url(int id) { return "https://rickandmortyapi.com/api/character/" + id; }

    private RickMortyLocationDto ubicacion(List<String> residentes) {
        return new RickMortyLocationDto(3, "Citadel of Ricks", "Space station", "unknown", residentes);
    }

    private RickMortyCharacterDto personaje(int id, String estado) {
        return new RickMortyCharacterDto(id, "Personaje " + id, estado, "Human", "unknown", null, List.of());
    }

    private HttpClientErrorException noEncontrado() {
        return HttpClientErrorException.create(HttpStatus.NOT_FOUND, "Not Found", HttpHeaders.EMPTY, new byte[0], null);
    }
}
