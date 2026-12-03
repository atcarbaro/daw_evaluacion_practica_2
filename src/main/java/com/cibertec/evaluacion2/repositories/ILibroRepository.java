package com.cibertec.evaluacion2.repositories;

import com.cibertec.evaluacion2.entity.LibroEntity;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface ILibroRepository extends JpaRepository<LibroEntity, Integer> {
    boolean existsByIsbn(String isbn);
    boolean existsByIsbnAndIdNot(String isbn, Integer id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select l from LibroEntity l where l.id = :id")
    Optional<LibroEntity> buscarParaEscritura(@Param("id") Integer id);
}
