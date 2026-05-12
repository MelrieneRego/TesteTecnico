package com.biblioteca.dto;

import com.biblioteca.domain.GeneroPojo;
import jakarta.validation.constraints.*;

import java.time.Year;

public record LivroRequestDTO(

        @NotBlank(message = "Título é obrigatório")
        @Size(max = 255, message = "Título deve ter no máximo 255 caracteres")
        String titulo,

        @NotBlank(message = "Autor é obrigatório")
        @Size(max = 255, message = "Autor deve ter no máximo 255 caracteres")
        String autor,

        @NotBlank(message = "ISBN é obrigatório")
        @Size(min = 10, max = 17, message = "ISBN deve ter entre 10 e 17 caracteres")
        String isbn,

        @NotNull(message = "Ano de publicação é obrigatório")
        @Min(value = 1000, message = "Ano de publicação deve ser maior que 1000")
        Integer anoPublicacao,

        @NotNull(message = "Gênero é obrigatório")
        GeneroPojo genero,

        @NotNull(message = "Disponibilidade é obrigatória")
        Boolean disponivel

) {
    public LivroRequestDTO {
        if (anoPublicacao != null && anoPublicacao > Year.now().getValue()) {
            throw new IllegalArgumentException(
                    "Ano de publicação não pode ser maior que o ano atual (" + Year.now().getValue() + ")"
            );
        }
    }
}
