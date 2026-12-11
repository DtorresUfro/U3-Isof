# ContratoAPI

## Contrato de acceso a Rick and Morty API

Este documento fija una interfaz común para consultar la API oficial desde el proyecto Spring Boot. Define métodos, parámetros, tipos de datos, paginación y errores. No define rutas ni respuestas de los endpoints de la aplicación.

## Configuración técnica

- Java 21 y Spring Boot 4.1.1, según el [POM de la plantilla](https://github.com/ISOFT-UFRO/rickmorty-api-template/blob/main/pom.xml).
- Cliente HTTP recomendado: `RestClient` de Spring, disponible con la dependencia `spring-boot-starter-webmvc` de la plantilla.
- URL base: `https://rickandmortyapi.com/api`.
- La URL base se puede definir como `rickmorty.api.base-url` en `application.properties`. Si se añade, se conserva sin cambios `server.port=${APP_PORT:3001}`.
- Documentación de referencia: [Rick and Morty API](https://rickandmortyapi.com/documentation) y [Spring RestClient](https://docs.spring.io/spring-framework/reference/integration/rest-clients.html).

## Clase y métodos públicos

Paquete sugerido: `cl.ufro.isoft.rickmorty.api`.

```java
List<RickMortyCharacterDto> buscarPersonajes(String especie, String estado);
RickMortyLocationDto obtenerUbicacion(int id);
List<RickMortyCharacterDto> obtenerPersonajesPorIds(Collection<Integer> ids);
List<RickMortyEpisodeDto> listarEpisodios();
```

Los métodos son síncronos: devuelven el resultado completo o lanzan una excepción. Las llamadas HTTP se construyen y ejecutan dentro del cliente, no en los servicios que lo consumen.

### `buscarPersonajes(String especie, String estado)`

| Elemento | Contrato |
|---|---|
| `especie` | Obligatoria y no vacía. Se envía como filtro `species`. |
| `estado` | Opcional. `null` o texto vacío significa que no se agrega el filtro `status`. |
| Retorno | Lista plana de `RickMortyCharacterDto` con todos los resultados de todas las páginas. Lista vacía si no hay coincidencias. |
| Orden | No se garantiza un orden específico. |

El cliente codifica los valores como parámetros URI. No concatena directamente los valores de filtros a la URL.

### `obtenerUbicacion(int id)`

| Elemento | Contrato |
|---|---|
| `id` | ID positivo de la ubicación. Un valor menor o igual a cero es inválido y no genera petición HTTP. |
| Retorno | Un `RickMortyLocationDto` con sus referencias de residentes. |
| Ubicación inexistente | Propaga el error HTTP 404 de la API; no devuelve una ubicación vacía ni inventada. |

### `obtenerPersonajesPorIds(Collection<Integer> ids)`

| Elemento | Contrato |
|---|---|
| `ids` | Colección de IDs. Se eliminan duplicados conservando una sola consulta por ID. |
| Colección nula o vacía | Devuelve lista vacía sin petición HTTP. |
| Retorno | Lista plana de `RickMortyCharacterDto`. La respuesta de un ID y la de varios IDs se normalizan al mismo tipo de retorno. |
| Lotes | Divide la colección en grupos de hasta 100 IDs para evitar una petición individual por personaje y URLs excesivamente largas. |
| Orden | No se garantiza que la API devuelva los resultados en el mismo orden de entrada. |

### `listarEpisodios()`

| Elemento | Contrato |
|---|---|
| Parámetros | Ninguno. |
| Retorno | Lista plana de `RickMortyEpisodeDto` con todos los episodios de todas las páginas. |
| Filtrado | No filtra por temporada ni calcula cantidades. |

## DTOs compartidos

Los DTOs representan el esquema de entrada de Rick and Morty API. Sus campos conservan los nombres y significados de la API; no son los DTOs de salida de los endpoints del proyecto.

| Tipo | Campos requeridos |
|---|---|
| `RickMortyCharacterDto` | `id`, `name`, `status`, `species`, `gender`, `location` y `episode` (lista de URLs de episodios). |
| `RickMortyLocationDto` | `id`, `name`, `type`, `dimension` y `residents` (lista de URLs de personajes). |
| `RickMortyEpisodeDto` | `episode` (código, por ejemplo `S01E01`), `name`, `air_date` y `characters` (lista de URLs de personajes). |
| `RickMortyReferenceDto` | `name` y `url`, para el objeto `location` de un personaje. |
| `RickMortyApiPageDto<T>` | `info` y `results`. `info` incluye `count`, `pages`, `next` y `prev`; `results` contiene los elementos de esa página. |

Si en Java se usa `airDate`, se anota con `@JsonProperty("air_date")`. `status` y `gender` son propiedades diferentes y no deben intercambiarse.

Ubicación sugerida de los modelos:

```text
src/main/java/cl/ufro/isoft/rickmorty/api/dto/
```

## Contrato de paginación

Los endpoints de colección devuelven una estructura con `info` y `results`. El cliente debe:

1. Consultar la primera página del recurso.
2. Agregar los elementos de `results` a la lista acumulada.
3. Mientras `info.next` no sea `null`, consultar exactamente esa URL y agregar sus resultados.
4. Detenerse cuando `info.next` sea `null` y devolver la lista acumulada.

Cada URL de página se consulta una sola vez. No se asume que todos los resultados caben en la primera página ni se vuelve a agregar el filtro al URL de `info.next`.

`obtenerPersonajesPorIds` usa consultas por lote, no la paginación de colecciones. Para una colección de 101 IDs, el límite acordado implica dos solicitudes: una de 100 IDs y otra de 1.

## Errores y valores vacíos

- `buscarPersonajes`: si la API responde 404 a la consulta filtrada por ausencia de coincidencias, devuelve una lista vacía.
- `obtenerUbicacion`: conserva el 404 cuando no existe la ubicación.
- Errores de conexión, JSON inválido, HTTP 429 o HTTP 5xx se propagan como `RestClientException` o como una excepción envolvente que conserve la causa original.
- No se transforman errores de la API en listas vacías, conteos cero ni objetos por defecto.
- No se realizan reintentos automáticos. Una nueva petición debe decidirse fuera del cliente.
- Una respuesta con una URL `info.next` repetida se trata como error para evitar un ciclo de paginación.

## Ejemplos de invocación

```java
cliente.buscarPersonajes("Alien", "unknown");
cliente.buscarPersonajes("Human", null);
cliente.obtenerUbicacion(3);
cliente.obtenerPersonajesPorIds(idsDeResidentes);
cliente.listarEpisodios();
```
