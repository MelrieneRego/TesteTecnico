package com.biblioteca.controller;

import com.biblioteca.domain.GeneroPojo;
import com.biblioteca.dto.ErroResponseDTO;
import com.biblioteca.dto.LivroRequestDTO;
import com.biblioteca.dto.LivroResponseDTO;
import com.biblioteca.service.LivroService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/livros")
@RequiredArgsConstructor
@Validated
@Tag(name = "Livros", description = "API de gerenciamento de livros da biblioteca")
public class LivroController {

    private final LivroService livroService;

    @PostMapping
    @Operation(summary = "Cria um novo livro", description = "Cadastra um livro na biblioteca")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Livro criado com sucesso",
                    content = @Content(schema = @Schema(implementation = LivroResponseDTO.class))),
            @ApiResponse(responseCode = "400", description = "Dados inválidos",
                    content = @Content(schema = @Schema(implementation = ErroResponseDTO.class))),
            @ApiResponse(responseCode = "409", description = "ISBN já cadastrado",
                    content = @Content(schema = @Schema(implementation = ErroResponseDTO.class)))
    })
    public ResponseEntity<LivroResponseDTO> criar(@Valid @RequestBody LivroRequestDTO request) {
        LivroResponseDTO livro = livroService.criar(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(livro);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Busca livro por ID", description = "Retorna os dados de um livro. Resultado cacheado por 10 minutos.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Livro encontrado",
                    content = @Content(schema = @Schema(implementation = LivroResponseDTO.class))),
            @ApiResponse(responseCode = "404", description = "Livro não encontrado",
                    content = @Content(schema = @Schema(implementation = ErroResponseDTO.class)))
    })
    public ResponseEntity<LivroResponseDTO> buscarPorId(
            @Parameter(description = "ID do livro") @PathVariable String id) {
        return ResponseEntity.ok(livroService.buscarPorId(id));
    }

    @GetMapping
    @Operation(summary = "Lista livros com paginação", description = "Retorna lista paginada de livros, com filtro opcional por gênero")
    @ApiResponse(responseCode = "200", description = "Lista retornada com sucesso")
    public ResponseEntity<Page<LivroResponseDTO>> listar(
            @Parameter(description = "Número da página (começa em 0)")
            @RequestParam(defaultValue = "0") @Min(0) int pagina,

            @Parameter(description = "Tamanho da página")
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) int tamanho,

            @Parameter(description = "Filtro por gênero literário")
            @RequestParam(required = false) GeneroPojo genero) {
        return ResponseEntity.ok(livroService.listar(pagina, tamanho, genero));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Atualiza um livro", description = "Atualiza os dados de um livro e invalida o cache")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Livro atualizado com sucesso",
                    content = @Content(schema = @Schema(implementation = LivroResponseDTO.class))),
            @ApiResponse(responseCode = "400", description = "Dados inválidos",
                    content = @Content(schema = @Schema(implementation = ErroResponseDTO.class))),
            @ApiResponse(responseCode = "404", description = "Livro não encontrado",
                    content = @Content(schema = @Schema(implementation = ErroResponseDTO.class))),
            @ApiResponse(responseCode = "409", description = "ISBN já cadastrado",
                    content = @Content(schema = @Schema(implementation = ErroResponseDTO.class)))
    })
    public ResponseEntity<LivroResponseDTO> atualizar(
            @Parameter(description = "ID do livro") @PathVariable String id,
            @Valid @RequestBody LivroRequestDTO request) {
        return ResponseEntity.ok(livroService.atualizar(id, request));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Remove um livro", description = "Remove um livro por ID e invalida o cache")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Livro removido com sucesso"),
            @ApiResponse(responseCode = "404", description = "Livro não encontrado",
                    content = @Content(schema = @Schema(implementation = ErroResponseDTO.class)))
    })
    public ResponseEntity<Void> deletar(
            @Parameter(description = "ID do livro") @PathVariable String id) {
        livroService.deletar(id);
        return ResponseEntity.noContent().build();
    }
}
