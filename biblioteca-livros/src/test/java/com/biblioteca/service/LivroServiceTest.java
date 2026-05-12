package com.biblioteca.service;

import com.biblioteca.domain.GeneroPojo;
import com.biblioteca.domain.Livro;
import com.biblioteca.dto.LivroRequestDTO;
import com.biblioteca.dto.LivroResponseDTO;
import com.biblioteca.exception.NegocioException;
import com.biblioteca.repository.LivroRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.modelmapper.ModelMapper;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("LivroService - Testes Unitários")
class LivroServiceTest {

    @Mock
    private LivroRepository livroRepository;

    @Mock
    private ModelMapper modelMapper;

    @InjectMocks
    private LivroService livroService;

    private LivroRequestDTO requestDTO;
    private Livro livro;
    private LivroResponseDTO responseDTO;
    private static final String ID = "64f1a2b3c4d5e6f7a8b9c0d1";

    @BeforeEach
    void setUp() {
        requestDTO = new LivroRequestDTO(
                "Clean Code",
                "Robert C. Martin",
                "978-0132350884",
                2008,
                GeneroPojo.TECNOLOGIA,
                true
        );

        livro = new Livro();
        livro.setId(ID);
        livro.setTitulo("Clean Code");
        livro.setAutor("Robert C. Martin");
        livro.setIsbn("978-0132350884");
        livro.setAnoPublicacao(2008);
        livro.setGenero(GeneroPojo.TECNOLOGIA);
        livro.setDisponivel(true);
        livro.setDataInclusao(LocalDateTime.now());

        responseDTO = new LivroResponseDTO(
                ID, "Clean Code", "Robert C. Martin",
                "978-0132350884", 2008, GeneroPojo.TECNOLOGIA,
                true, livro.getDataInclusao(), null
        );
    }

    @Nested
    @DisplayName("criar()")
    class CriarTests {

        @Test
        @DisplayName("deve criar livro com sucesso quando dados válidos")
        void deveCriarLivroComSucesso() {
            when(livroRepository.existsByIsbn(requestDTO.isbn())).thenReturn(false);
            when(modelMapper.map(requestDTO, Livro.class)).thenReturn(livro);
            when(livroRepository.save(livro)).thenReturn(livro);
            when(modelMapper.map(livro, LivroResponseDTO.class)).thenReturn(responseDTO);

            LivroResponseDTO resultado = livroService.criar(requestDTO);

            assertThat(resultado).isNotNull();
            assertThat(resultado.id()).isEqualTo(ID);
            assertThat(resultado.titulo()).isEqualTo("Clean Code");
            verify(livroRepository).save(livro);
        }

        @Test
        @DisplayName("deve lançar NegocioException quando ISBN já existe")
        void deveLancarExcecaoQuandoIsbnDuplicado() {
            when(livroRepository.existsByIsbn(requestDTO.isbn())).thenReturn(true);

            assertThatThrownBy(() -> livroService.criar(requestDTO))
                    .isInstanceOf(NegocioException.class)
                    .satisfies(ex -> {
                        NegocioException neg = (NegocioException) ex;
                        assertThat(neg.getCodigo()).isEqualTo("ISBN_DUPLICADO");
                        assertThat(neg.getStatus()).isEqualTo(HttpStatus.CONFLICT);
                    });

            verify(livroRepository, never()).save(any());
        }
    }

    @Nested
    @DisplayName("buscarPorId()")
    class BuscarPorIdTests {

        @Test
        @DisplayName("deve retornar livro quando ID existe")
        void deveRetornarLivroQuandoIdExiste() {
            when(livroRepository.findById(ID)).thenReturn(Optional.of(livro));
            when(modelMapper.map(livro, LivroResponseDTO.class)).thenReturn(responseDTO);

            LivroResponseDTO resultado = livroService.buscarPorId(ID);

            assertThat(resultado).isNotNull();
            assertThat(resultado.id()).isEqualTo(ID);
        }

        @Test
        @DisplayName("deve lançar NegocioException quando livro não encontrado")
        void deveLancarExcecaoQuandoLivroNaoEncontrado() {
            when(livroRepository.findById(ID)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> livroService.buscarPorId(ID))
                    .isInstanceOf(NegocioException.class)
                    .satisfies(ex -> {
                        NegocioException neg = (NegocioException) ex;
                        assertThat(neg.getCodigo()).isEqualTo("LIVRO_NAO_ENCONTRADO");
                        assertThat(neg.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
                        assertThat(neg.getMessage()).contains(ID);
                    });
        }
    }

    @Nested
    @DisplayName("listar()")
    class ListarTests {

        @Test
        @DisplayName("deve listar livros sem filtro de gênero")
        void deveListarLivrosSemFiltro() {
            Page<Livro> page = new PageImpl<>(List.of(livro));
            when(livroRepository.findAll(any(Pageable.class))).thenReturn(page);
            when(modelMapper.map(livro, LivroResponseDTO.class)).thenReturn(responseDTO);

            Page<LivroResponseDTO> resultado = livroService.listar(0, 10, null);

            assertThat(resultado).isNotNull();
            assertThat(resultado.getContent()).hasSize(1);
            verify(livroRepository).findAll(any(Pageable.class));
            verify(livroRepository, never()).findByGenero(any(), any());
        }

        @Test
        @DisplayName("deve listar livros filtrando por gênero")
        void deveListarLivrosFiltrandoPorGenero() {
            Page<Livro> page = new PageImpl<>(List.of(livro));
            when(livroRepository.findByGenero(eq(GeneroPojo.TECNOLOGIA), any(Pageable.class))).thenReturn(page);
            when(modelMapper.map(livro, LivroResponseDTO.class)).thenReturn(responseDTO);

            Page<LivroResponseDTO> resultado = livroService.listar(0, 10, GeneroPojo.TECNOLOGIA);

            assertThat(resultado.getContent()).hasSize(1);
            verify(livroRepository).findByGenero(eq(GeneroPojo.TECNOLOGIA), any(Pageable.class));
            verify(livroRepository, never()).findAll(any(Pageable.class));
        }
    }

    @Nested
    @DisplayName("atualizar()")
    class AtualizarTests {

        @Test
        @DisplayName("deve atualizar livro com sucesso")
        void deveAtualizarLivroComSucesso() {
            when(livroRepository.findById(ID)).thenReturn(Optional.of(livro));
            when(livroRepository.existsByIsbnAndIdNot(requestDTO.isbn(), ID)).thenReturn(false);
            when(livroRepository.save(livro)).thenReturn(livro);
            when(modelMapper.map(livro, LivroResponseDTO.class)).thenReturn(responseDTO);

            LivroResponseDTO resultado = livroService.atualizar(ID, requestDTO);

            assertThat(resultado).isNotNull();
            verify(livroRepository).save(livro);
        }

        @Test
        @DisplayName("deve lançar NegocioException quando livro não encontrado na atualização")
        void deveLancarExcecaoQuandoLivroNaoEncontradoNaAtualizacao() {
            when(livroRepository.findById(ID)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> livroService.atualizar(ID, requestDTO))
                    .isInstanceOf(NegocioException.class)
                    .satisfies(ex -> {
                        NegocioException neg = (NegocioException) ex;
                        assertThat(neg.getCodigo()).isEqualTo("LIVRO_NAO_ENCONTRADO");
                        assertThat(neg.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
                    });

            verify(livroRepository, never()).save(any());
        }

        @Test
        @DisplayName("deve lançar NegocioException quando ISBN já usado por outro livro")
        void deveLancarExcecaoQuandoIsbnUsadoPorOutroLivro() {
            when(livroRepository.findById(ID)).thenReturn(Optional.of(livro));
            when(livroRepository.existsByIsbnAndIdNot(requestDTO.isbn(), ID)).thenReturn(true);

            assertThatThrownBy(() -> livroService.atualizar(ID, requestDTO))
                    .isInstanceOf(NegocioException.class)
                    .satisfies(ex -> {
                        NegocioException neg = (NegocioException) ex;
                        assertThat(neg.getCodigo()).isEqualTo("ISBN_DUPLICADO");
                        assertThat(neg.getStatus()).isEqualTo(HttpStatus.CONFLICT);
                    });

            verify(livroRepository, never()).save(any());
        }
    }

    @Nested
    @DisplayName("deletar()")
    class DeletarTests {

        @Test
        @DisplayName("deve deletar livro com sucesso")
        void deveDeletarLivroComSucesso() {
            when(livroRepository.findById(ID)).thenReturn(Optional.of(livro));
            doNothing().when(livroRepository).delete(livro);

            livroService.deletar(ID);

            verify(livroRepository).delete(livro);
        }

        @Test
        @DisplayName("deve lançar NegocioException quando livro não encontrado na exclusão")
        void deveLancarExcecaoQuandoLivroNaoEncontradoNaExclusao() {
            when(livroRepository.findById(ID)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> livroService.deletar(ID))
                    .isInstanceOf(NegocioException.class)
                    .satisfies(ex -> {
                        NegocioException neg = (NegocioException) ex;
                        assertThat(neg.getCodigo()).isEqualTo("LIVRO_NAO_ENCONTRADO");
                        assertThat(neg.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
                    });

            verify(livroRepository, never()).delete(any());
        }
    }
}
