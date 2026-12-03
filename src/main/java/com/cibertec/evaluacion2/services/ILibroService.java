package com.cibertec.evaluacion2.services;

import com.cibertec.evaluacion2.dtos.LibroRequest;
import com.cibertec.evaluacion2.dtos.LibroResponse;

import java.util.List;

public interface ILibroService {
    List<LibroResponse> listar();
    LibroResponse buscar(Integer id);
    LibroResponse crear(LibroRequest solicitud);
    LibroResponse actualizar(Integer id, LibroRequest solicitud);
    void eliminar(Integer id);
    LibroResponse reservar(Integer id, int cantidad);
}
