package com.cibertec.evaluacion2.services;

import com.cibertec.evaluacion2.dtos.LibroRequest;
import com.cibertec.evaluacion2.dtos.LibroResponse;
import com.cibertec.evaluacion2.entity.LibroEntity;
import com.cibertec.evaluacion2.repositories.ILibroRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.sql.SQLException;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class LibroService implements ILibroService {
    private final ILibroRepository libros;

    @Override
    public List<LibroResponse> listar() {
        return libros.findAll(Sort.by("id")).stream().map(this::toResponse).toList();
    }

    @Override
    public LibroResponse buscar(Integer id) {
        return libros.findById(id).map(this::toResponse).orElseThrow(this::noEncontrado);
    }

    @Override
    @Transactional
    public LibroResponse crear(LibroRequest solicitud) {
        if (libros.existsByIsbn(solicitud.getIsbn())) {
            throw isbnDuplicado();
        }
        LibroEntity libro = LibroEntity.builder()
                .titulo(solicitud.getTitulo())
                .autor(solicitud.getAutor())
                .isbn(solicitud.getIsbn())
                .stock(solicitud.getStock())
                .build();
        return guardar(libro);
    }

    @Override
    @Transactional
    public LibroResponse actualizar(Integer id, LibroRequest solicitud) {
        LibroEntity libro = buscarParaEscritura(id);
        if (libros.existsByIsbnAndIdNot(solicitud.getIsbn(), id)) {
            throw isbnDuplicado();
        }
        libro.actualizar(solicitud.getTitulo(), solicitud.getAutor(), solicitud.getIsbn(), solicitud.getStock());
        return guardar(libro);
    }

    @Override
    @Transactional
    public void eliminar(Integer id) {
        libros.delete(buscarParaEscritura(id));
    }

    @Override
    @Transactional
    public LibroResponse reservar(Integer id, int cantidad) {
        if (cantidad <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La cantidad debe ser mayor que cero");
        }
        LibroEntity libro = buscarParaEscritura(id);
        if (libro.getStock() == 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "El libro no tiene stock disponible");
        }
        if (cantidad > libro.getStock()) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_CONTENT, "El stock disponible es insuficiente");
        }
        libro.descontarStock(cantidad);
        return toResponse(libro);
    }

    private LibroEntity buscarParaEscritura(Integer id) {
        return libros.buscarParaEscritura(id).orElseThrow(this::noEncontrado);
    }

    private LibroResponse guardar(LibroEntity libro) {
        try {
            return toResponse(libros.saveAndFlush(libro));
        } catch (DataIntegrityViolationException ex) {
            if (ex.getMostSpecificCause() instanceof SQLException sql
                    && (sql.getErrorCode() == 2601 || sql.getErrorCode() == 2627)) {
                throw isbnDuplicado();
            }
            throw ex;
        }
    }

    private ResponseStatusException noEncontrado() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Libro no encontrado");
    }

    private ResponseStatusException isbnDuplicado() {
        return new ResponseStatusException(HttpStatus.CONFLICT, "El ISBN ya está registrado");
    }

    private LibroResponse toResponse(LibroEntity libro) {
        LibroResponse respuesta = new LibroResponse();
        respuesta.setId(libro.getId());
        respuesta.setTitulo(libro.getTitulo());
        respuesta.setAutor(libro.getAutor());
        respuesta.setIsbn(libro.getIsbn());
        respuesta.setStock(libro.getStock());
        return respuesta;
    }
}
