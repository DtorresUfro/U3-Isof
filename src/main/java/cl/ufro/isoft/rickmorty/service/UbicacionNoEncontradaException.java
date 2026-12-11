package cl.ufro.isoft.rickmorty.service;

public class UbicacionNoEncontradaException extends RuntimeException {
    public UbicacionNoEncontradaException(int id, Throwable causa) {
        super("Ubicación '" + id + "' no encontrada", causa);
    }
}
