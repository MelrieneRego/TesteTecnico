package com.biblioteca.exception;

import com.biblioteca.dto.ErroResponseDTO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.util.UUID;
import java.util.stream.Collectors;

@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

    @ExceptionHandler(NegocioException.class)
    public ResponseEntity<ErroResponseDTO> handleNegocioException(NegocioException ex) {
        // Log sem expor mensagem de negócio que pode conter dados do usuário
        log.warn("Exceção de negócio: codigo={}", ex.getCodigo());
        return ResponseEntity.status(ex.getStatus())
                .body(new ErroResponseDTO(ex.getCodigo(), ex.getMessage()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErroResponseDTO> handleValidationException(MethodArgumentNotValidException ex) {
        String errorId = UUID.randomUUID().toString();
        // Nunca logar os valores enviados pelo usuário (CWE-532)
        log.warn("Erro de validação de entrada, errorId={}", errorId);

        String mensagem = ex.getBindingResult().getAllErrors().stream()
                .map(error -> {
                    if (error instanceof FieldError fe) {
                        return fe.getField() + ": " + fe.getDefaultMessage();
                    }
                    return error.getDefaultMessage();
                })
                .sorted()
                .collect(Collectors.joining("; "));

        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(new ErroResponseDTO("DADOS_INVALIDOS", mensagem));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ErroResponseDTO> handleIllegalArgumentException(IllegalArgumentException ex) {
        String errorId = UUID.randomUUID().toString();
        log.warn("Argumento inválido, errorId={}", errorId);
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(new ErroResponseDTO("DADOS_INVALIDOS", ex.getMessage()));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErroResponseDTO> handleHttpMessageNotReadable(HttpMessageNotReadableException ex) {
        String errorId = UUID.randomUUID().toString();
        log.warn("Requisição ilegível, errorId={}", errorId);
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(new ErroResponseDTO("REQUISICAO_INVALIDA", "Corpo da requisição inválido ou malformado"));
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErroResponseDTO> handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
        String errorId = UUID.randomUUID().toString();
        log.warn("Tipo de parâmetro inválido, parametro={}, errorId={}", ex.getName(), errorId);
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(new ErroResponseDTO("PARAMETRO_INVALIDO",
                        "Parâmetro '" + ex.getName() + "' com tipo inválido"));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErroResponseDTO> handleGenericException(Exception ex) {
        // Nunca expor detalhes internos da exceção ao usuário (CWE-209)
        String errorId = UUID.randomUUID().toString();
        log.error("Erro interno não tratado, errorId={}", errorId, ex);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(new ErroResponseDTO("ERRO_INTERNO", "Ocorreu um erro interno. Por favor, tente novamente."));
    }
}
