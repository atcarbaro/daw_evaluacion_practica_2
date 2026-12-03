package com.cibertec.evaluacion2.dtos;

import lombok.Data;

@Data
public class LibroResponse {
    private Integer id;
    private String titulo;
    private String autor;
    private String isbn;
    private int stock;
}
