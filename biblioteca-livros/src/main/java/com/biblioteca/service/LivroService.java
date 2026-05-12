package com.biblioteca.service;

import com.biblioteca.config.RedisConfig;
import com.biblioteca.domain.GeneroPojo;
import com.biblioteca.domain.Livro;
import com.biblioteca.dto.LivroRequestDTO;
import com.biblioteca.dto.LivroResponseDTO;
import com.biblioteca.exception.NegocioException;
import com.biblioteca.repository.LivroRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class LivroService {

    private final LivroRepository livroRepository;
    private final ModelMapper modelMapper;

    public LivroResponseDTO criar(LivroRequestDTO request) {
        // Validação server-side de ISBN único
        if (livroRepository.existsByIsbn(request.isbn())) {
            throw new NegocioException(
                    "ISBN_DUPLICADO",
                    "Já existe um livro cadastrado com o ISBN informado.",
                    HttpStatus.CONFLICT
            );
        }

        Livro livro = modelMapper.map(request, Livro.class);
        Livro salvo = livroRepository.save(livro);

        log.info("Livro criado com sucesso, id={}", salvo.getId());
        return modelMapper.map(salvo, LivroResponseDTO.class);
    }

    @Cacheable(value = RedisConfig.CACHE_LIVRO, key = "#id")
    public LivroResponseDTO buscarPorId(String id) {
        Livro livro = buscarEntidadePorId(id);
        log.info("Livro consultado, id={}", id);
        return modelMapper.map(livro, LivroResponseDTO.class);
    }

    public Page<LivroResponseDTO> listar(int pagina, int tamanho, GeneroPojo genero) {
        Pageable pageable = PageRequest.of(pagina, tamanho, Sort.by("titulo").ascending());

        Page<Livro> pageLivros = (genero != null)
                ? livroRepository.findByGenero(genero, pageable)
                : livroRepository.findAll(pageable);

        return pageLivros.map(livro -> modelMapper.map(livro, LivroResponseDTO.class));
    }

    @CacheEvict(value = RedisConfig.CACHE_LIVRO, key = "#id")
    public LivroResponseDTO atualizar(String id, LivroRequestDTO request) {
        Livro livro = buscarEntidadePorId(id);

        // Valida unicidade do ISBN excluindo o próprio registro
        if (livroRepository.existsByIsbnAndIdNot(request.isbn(), id)) {
            throw new NegocioException(
                    "ISBN_DUPLICADO",
                    "Já existe um livro cadastrado com o ISBN informado.",
                    HttpStatus.CONFLICT
            );
        }

        livro.setTitulo(request.titulo());
        livro.setAutor(request.autor());
        livro.setIsbn(request.isbn());
        livro.setAnoPublicacao(request.anoPublicacao());
        livro.setGenero(request.genero());
        livro.setDisponivel(request.disponivel());

        Livro atualizado = livroRepository.save(livro);
        log.info("Livro atualizado, id={}", id);
        return modelMapper.map(atualizado, LivroResponseDTO.class);
    }

    @CacheEvict(value = RedisConfig.CACHE_LIVRO, key = "#id")
    public void deletar(String id) {
        Livro livro = buscarEntidadePorId(id);
        livroRepository.delete(livro);
        log.info("Livro removido, id={}", id);
    }

    private Livro buscarEntidadePorId(String id) {
        return livroRepository.findById(id)
                .orElseThrow(() -> new NegocioException(
                        "LIVRO_NAO_ENCONTRADO",
                        "Livro com id '" + id + "' não encontrado.",
                        HttpStatus.NOT_FOUND
                ));
    }
}
