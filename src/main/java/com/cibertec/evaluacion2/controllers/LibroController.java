package com.cibertec.evaluacion2.controllers;

import com.cibertec.evaluacion2.dtos.LibroRequest;
import com.cibertec.evaluacion2.dtos.LibroResponse;
import com.cibertec.evaluacion2.dtos.ReservaRequest;
import com.cibertec.evaluacion2.services.ILibroService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/libros")
@RequiredArgsConstructor
public class LibroController {
    private final ILibroService libros;

    @GetMapping
    public List<LibroResponse> listar() {
        return libros.listar();
    }

    @GetMapping("/{id}")
    public LibroResponse buscar(@PathVariable Integer id) {
        return libros.buscar(id);
    }

    @PostMapping
    public ResponseEntity<LibroResponse> crear(@Valid @RequestBody LibroRequest solicitud) {
        LibroResponse libro = libros.crear(solicitud);
        return ResponseEntity.created(URI.create("/api/libros/" + libro.getId())).body(libro);
    }

    @PutMapping("/{id}")
    public LibroResponse actualizar(@PathVariable Integer id, @Valid @RequestBody LibroRequest solicitud) {
        return libros.actualizar(id, solicitud);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Integer id) {
        libros.eliminar(id);
        return ResponseEntity.noContent().header("X-Message", "Libro eliminado correctamente").build();
    }

    @PostMapping("/{id}/reservas")
    public LibroResponse reservar(@PathVariable Integer id, @Valid @RequestBody ReservaRequest solicitud) {
        return libros.reservar(id, solicitud.getCantidad());
    }
}
