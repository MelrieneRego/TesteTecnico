package com.biblioteca.dto;

import java.time.LocalDateTime;

public record ErroResponseDTO(
        String codigo,
        String mensagem,
        LocalDateTime timestamp
) {
    public ErroResponseDTO(String codigo, String mensagem) {
        this(codigo, mensagem, LocalDateTime.now());
    }
}
