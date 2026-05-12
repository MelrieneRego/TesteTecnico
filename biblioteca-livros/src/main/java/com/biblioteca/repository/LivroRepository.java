package com.biblioteca.repository;

import com.biblioteca.domain.GeneroPojo;
import com.biblioteca.domain.Livro;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface LivroRepository extends MongoRepository<Livro, String> {

    boolean existsByIsbn(String isbn);

    boolean existsByIsbnAndIdNot(String isbn, String id);

    Optional<Livro> findByIsbn(String isbn);

    Page<Livro> findAll(Pageable pageable);

    Page<Livro> findByGenero(GeneroPojo genero, Pageable pageable);
}
