package com.cibertec.evaluacion2.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Nationalized;

@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(name = "libros")
public class LibroEntity extends IdEntity {
    @Nationalized
    @Column(nullable = false, length = 100)
    private String titulo;

    @Nationalized
    @Column(nullable = false, length = 100)
    private String autor;

    @Column(nullable = false, length = 13, unique = true)
    private String isbn;

    @Column(nullable = false)
    private int stock;

    @SuppressWarnings("unused")
    @Builder
    private static LibroEntity crear(String titulo, String autor, String isbn, int stock) {
        LibroEntity libro = new LibroEntity();
        libro.actualizar(titulo, autor, isbn, stock);
        return libro;
    }

    public void actualizar(String titulo, String autor, String isbn, int stock) {
        this.titulo = titulo.strip();
        this.autor = autor.strip();
        this.isbn = isbn;
        this.stock = stock;
    }

    public void descontarStock(int cantidad) {
        stock -= cantidad;
    }
}
