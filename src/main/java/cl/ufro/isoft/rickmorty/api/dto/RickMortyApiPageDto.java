package cl.ufro.isoft.rickmorty.api.dto;

import java.util.List;

/** Sobre paginado devuelto por los endpoints de colección de Rick and Morty API. */
public record RickMortyApiPageDto<T>(Info info, List<T> results) {

    public record Info(Integer count, Integer pages, String next, String prev) {
    }
}
