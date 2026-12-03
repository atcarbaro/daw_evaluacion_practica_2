package com.cibertec.evaluacion2;

import com.cibertec.evaluacion2.configuration.GlobalExceptionHandler;
import com.cibertec.evaluacion2.controllers.LibroController;
import com.cibertec.evaluacion2.services.ILibroService;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "spring.datasource.url=jdbc:h2:mem:biblioteca;MODE=MSSQLServer;INIT=CREATE SCHEMA IF NOT EXISTS dbo",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
class BibliotecaApiTest {
    private static final String LIBROS = "/api/libros";
    private static final AtomicLong ISBN = new AtomicLong(9780000000000L);
    private static final JsonMapper JSON = JsonMapper.builder().build();
    private static final HttpClient HTTP = HttpClient.newHttpClient();

    @LocalServerPort
    private int puerto;

    @Test
    void registraListaConsultaActualizaYElimina() throws Exception {
        String isbn = nuevoIsbn();
        var alta = enviar("POST", LIBROS, libro(isbn, 8));
        assertEquals(201, alta.statusCode());
        assertFalse(json(alta).has("message"));
        String ruta = alta.headers().firstValue("Location").orElseThrow();
        int id = json(alta).get("id").asInt();

        assertEquals(LIBROS + "/" + id, ruta);
        var consulta = json(enviar("GET", ruta, null));
        assertEquals(isbn, consulta.get("isbn").asString());
        assertFalse(consulta.has("message"));
        var listado = enviar("GET", LIBROS, null);
        assertEquals(200, listado.statusCode());
        assertFalse(listado.headers().firstValue("X-Message").isPresent());
        assertFalse(json(listado).isEmpty());

        var cambio = enviar("PUT", ruta, libro(isbn, 15));
        assertEquals(200, cambio.statusCode());
        assertFalse(json(cambio).has("message"));
        assertEquals(15, json(cambio).get("stock").asInt());
        var baja = enviar("DELETE", ruta, null);
        assertEquals(204, baja.statusCode());
        assertEquals("Libro eliminado correctamente", baja.headers().firstValue("X-Message").orElseThrow());
        assertEquals("", baja.body());

        comprobarError(enviar("GET", ruta, null), 404, ruta);
        comprobarError(enviar("PUT", ruta, libro(isbn, 1)), 404, ruta);
        comprobarError(enviar("DELETE", ruta, null), 404, ruta);
    }

    @Test
    void rechazaIsbnDuplicadoEnRegistroYActualizacion() throws Exception {
        String isbn = nuevoIsbn();
        registrar(isbn, 0);
        String otro = registrar(nuevoIsbn(), 0);
        comprobarError(enviar("POST", LIBROS, libro(isbn, 1)), 409, LIBROS);
        comprobarError(enviar("PUT", otro, libro(isbn, 1)), 409, otro);
    }

    @Test
    void rechazaDatosInvalidosYJsonMalFormado() throws Exception {
        String ruta = registrar(nuevoIsbn(), 2);
        comprobarError(enviar("POST", LIBROS, libro("123", 1)), 400, LIBROS);
        comprobarError(enviar("POST", LIBROS, libro(nuevoIsbn(), -1)), 400, LIBROS);
        comprobarError(enviar("POST", LIBROS,
                libro(nuevoIsbn(), 1).replace("Clean Code", "A".repeat(101))), 400, LIBROS);
        comprobarError(enviar("POST", LIBROS, "{"), 400, LIBROS);
        comprobarError(enviar("PUT", ruta, "{}"), 400, ruta);

        String reserva = ruta + "/reservas";
        comprobarError(enviar("POST", reserva, "{\"cantidad\":0}"), 400, reserva);
        comprobarError(enviar("POST", reserva, "{\"cantidad\":1.5}"), 400, reserva);
        comprobarError(enviar("POST", reserva, "{\"cantidad\":\"1\"}"), 400, reserva);
        comprobarError(enviar("POST", reserva, "{}"), 400, reserva);
    }

    @Test
    void reservaDescuentaStockYAplicaLosErroresDelContrato() throws Exception {
        String ruta = registrar(nuevoIsbn(), 3);
        String reserva = ruta + "/reservas";
        comprobarError(enviar("POST", reserva, "{\"cantidad\":4}"), 422, reserva);
        assertEquals(3, json(enviar("GET", ruta, null)).get("stock").asInt());

        var resultado = enviar("POST", reserva, "{\"cantidad\":3}");
        assertEquals(200, resultado.statusCode());
        assertFalse(json(resultado).has("message"));
        assertEquals(0, json(resultado).get("stock").asInt());
        assertEquals(0, json(enviar("GET", ruta, null)).get("stock").asInt());
        comprobarError(enviar("POST", reserva, "{\"cantidad\":1}"), 409, reserva);

        String inexistente = LIBROS + "/2147483647/reservas";
        comprobarError(enviar("POST", inexistente, "{\"cantidad\":1}"), 404, inexistente);
    }

    @Test
    void dosReservasSimultaneasNoPuedenConsumirElMismoEjemplar() throws Exception {
        String ruta = registrar(nuevoIsbn(), 1);
        var peticion = solicitud("POST", ruta + "/reservas", "{\"cantidad\":1}");
        var primera = HTTP.sendAsync(peticion, HttpResponse.BodyHandlers.ofString());
        var segunda = HTTP.sendAsync(peticion, HttpResponse.BodyHandlers.ofString());
        int codigoPrimero = primera.get(10, TimeUnit.SECONDS).statusCode();
        int codigoSegundo = segunda.get(10, TimeUnit.SECONDS).statusCode();
        assertEquals(200, Math.min(codigoPrimero, codigoSegundo));
        assertEquals(409, Math.max(codigoPrimero, codigoSegundo));
        assertEquals(0, json(enviar("GET", ruta, null)).get("stock").asInt());
    }

    @Test
    void devuelveUn500ConElFormatoDelContrato() throws Exception {
        ILibroService servicio = mock(ILibroService.class);
        when(servicio.listar()).thenThrow(new IllegalStateException("Detalle interno"));
        var mvc = MockMvcBuilders.standaloneSetup(new LibroController(servicio))
                .setControllerAdvice(new GlobalExceptionHandler()).build();
        mvc.perform(get(LIBROS))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.status").value(500))
                .andExpect(jsonPath("$.message").value("Error interno del servidor"))
                .andExpect(jsonPath("$.path").value(LIBROS));
    }

    private String registrar(String isbn, int stock) throws Exception {
        var respuesta = enviar("POST", LIBROS, libro(isbn, stock));
        assertEquals(201, respuesta.statusCode(), respuesta.body());
        return respuesta.headers().firstValue("Location").orElseThrow();
    }

    private String nuevoIsbn() {
        return Long.toString(ISBN.incrementAndGet());
    }

    private String libro(String isbn, int stock) {
        return """
                {"titulo":"Clean Code","autor":"Robert C. Martin","isbn":"%s","stock":%d}
                """.formatted(isbn, stock);
    }

    private HttpResponse<String> enviar(String metodo, String ruta, String cuerpo) throws Exception {
        return HTTP.send(solicitud(metodo, ruta, cuerpo), HttpResponse.BodyHandlers.ofString());
    }

    private HttpRequest solicitud(String metodo, String ruta, String cuerpo) {
        var builder = HttpRequest.newBuilder(URI.create("http://localhost:" + puerto + ruta));
        if (cuerpo == null) {
            return builder.method(metodo, HttpRequest.BodyPublishers.noBody()).build();
        }
        return builder.header("Content-Type", "application/json")
                .method(metodo, HttpRequest.BodyPublishers.ofString(cuerpo)).build();
    }

    private JsonNode json(HttpResponse<String> respuesta) {
        return JSON.readTree(respuesta.body());
    }

    private void comprobarError(HttpResponse<String> respuesta, int codigo, String ruta) {
        assertEquals(codigo, respuesta.statusCode(), respuesta.body());
        JsonNode error = json(respuesta);
        assertEquals(codigo, error.get("status").asInt());
        assertEquals(ruta, error.get("path").asString());
        assertFalse(error.get("timestamp").asString().isBlank());
        assertFalse(error.get("error").asString().isBlank());
        assertFalse(error.get("message").asString().isBlank());
    }
}
