package com.biblioteca.controller;

import com.biblioteca.domain.GeneroPojo;
import com.biblioteca.domain.Livro;
import com.biblioteca.dto.LivroRequestDTO;
import com.biblioteca.repository.LivroRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.MongoDBContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import redis.embedded.RedisServer;

import java.io.IOException;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
@Testcontainers
@ActiveProfiles("test")
@DisplayName("LivroController - Testes de Integração")
class LivroControllerIT {

    @Container
    static MongoDBContainer mongoDBContainer = new MongoDBContainer("mongo:7.0")
            .withReuse(true);

    private static RedisServer redisServer;

    @DynamicPropertySource
    static void configurarPropriedades(DynamicPropertyRegistry registry) {
        registry.add("spring.data.mongodb.uri", mongoDBContainer::getReplicaSetUrl);
    }

    @BeforeAll
    static void iniciarRedis() throws IOException {
        redisServer = new RedisServer(6370);
        redisServer.start();
    }

    @AfterAll
    static void pararRedis() throws IOException {
        if (redisServer != null) {
            redisServer.stop();
        }
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private LivroRepository livroRepository;

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    @BeforeEach
    void limparBaseDados() {
        livroRepository.deleteAll();
        // Limpa cache entre testes
        var keys = redisTemplate.keys("biblioteca:livro*");
        if (keys != null && !keys.isEmpty()) {
            redisTemplate.delete(keys);
        }
    }

    private LivroRequestDTO requestValido() {
        return new LivroRequestDTO(
                "Clean Code",
                "Robert C. Martin",
                "978-0132350884",
                2008,
                GeneroPojo.TECNOLOGIA,
                true
        );
    }

    // ─── POST /livros ────────────────────────────────────────────────────────────

    @Nested
    @DisplayName("POST /livros")
    class PostLivros {

        @Test
        @DisplayName("deve criar livro e retornar 201")
        void deveCriarLivro() throws Exception {
            mockMvc.perform(post("/livros")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(requestValido())))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.id").isNotEmpty())
                    .andExpect(jsonPath("$.titulo").value("Clean Code"))
                    .andExpect(jsonPath("$.isbn").value("978-0132350884"))
                    .andExpect(jsonPath("$.genero").value("TECNOLOGIA"))
                    .andExpect(jsonPath("$.dataInclusao").isNotEmpty());
        }

        @Test
        @DisplayName("deve retornar 409 quando ISBN duplicado")
        void deveRetornar409QuandoIsbnDuplicado() throws Exception {
            mockMvc.perform(post("/livros")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(requestValido())))
                    .andExpect(status().isCreated());

            mockMvc.perform(post("/livros")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(requestValido())))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.codigo").value("ISBN_DUPLICADO"));
        }

        @Test
        @DisplayName("deve retornar 400 quando título está em branco")
        void deveRetornar400QuandoTituloEmBranco() throws Exception {
            LivroRequestDTO invalido = new LivroRequestDTO(
                    "", "Autor", "978-0132350884", 2008, GeneroPojo.TECNOLOGIA, true
            );

            mockMvc.perform(post("/livros")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(invalido)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.codigo").value("DADOS_INVALIDOS"));
        }

        @Test
        @DisplayName("deve retornar 400 quando ano de publicação inválido")
        void deveRetornar400QuandoAnoInvalido() throws Exception {
            String json = """
                    {
                      "titulo": "Livro",
                      "autor": "Autor",
                      "isbn": "978-0132350884",
                      "anoPublicacao": 999,
                      "genero": "TECNOLOGIA",
                      "disponivel": true
                    }
                    """;

            mockMvc.perform(post("/livros")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(json))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.codigo").value("DADOS_INVALIDOS"));
        }

        @Test
        @DisplayName("deve retornar 400 quando gênero inválido")
        void deveRetornar400QuandoGeneroInvalido() throws Exception {
            String json = """
                    {
                      "titulo": "Livro",
                      "autor": "Autor",
                      "isbn": "978-0132350884",
                      "anoPublicacao": 2000,
                      "genero": "GENERO_INEXISTENTE",
                      "disponivel": true
                    }
                    """;

            mockMvc.perform(post("/livros")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(json))
                    .andExpect(status().isBadRequest());
        }

        @Test
        @DisplayName("deve retornar 400 quando campos obrigatórios ausentes")
        void deveRetornar400QuandoCamposAusentes() throws Exception {
            mockMvc.perform(post("/livros")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{}"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.codigo").value("DADOS_INVALIDOS"));
        }
    }

    // ─── GET /livros/{id} ────────────────────────────────────────────────────────

    @Nested
    @DisplayName("GET /livros/{id}")
    class GetLivroById {

        @Test
        @DisplayName("deve retornar livro existente com 200")
        void deveRetornarLivroExistente() throws Exception {
            Livro livro = criarLivroNoBanco();

            mockMvc.perform(get("/livros/{id}", livro.getId()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id").value(livro.getId()))
                    .andExpect(jsonPath("$.titulo").value("Clean Code"));
        }

        @Test
        @DisplayName("deve retornar 404 quando livro não encontrado")
        void deveRetornar404QuandoNaoEncontrado() throws Exception {
            mockMvc.perform(get("/livros/{id}", "id-inexistente"))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.codigo").value("LIVRO_NAO_ENCONTRADO"))
                    .andExpect(jsonPath("$.timestamp").isNotEmpty());
        }
    }

    // ─── GET /livros ─────────────────────────────────────────────────────────────

    @Nested
    @DisplayName("GET /livros")
    class GetLivros {

        @Test
        @DisplayName("deve listar livros paginados")
        void deveListarLivrosPaginados() throws Exception {
            criarLivroNoBanco();

            mockMvc.perform(get("/livros")
                            .param("pagina", "0")
                            .param("tamanho", "10"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content").isArray())
                    .andExpect(jsonPath("$.content", hasSize(1)))
                    .andExpect(jsonPath("$.totalElements").value(1));
        }

        @Test
        @DisplayName("deve listar livros filtrados por gênero")
        void deveListarLivrosFiltradosPorGenero() throws Exception {
            criarLivroNoBanco();

            mockMvc.perform(get("/livros")
                            .param("genero", "TECNOLOGIA"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content", hasSize(1)));

            mockMvc.perform(get("/livros")
                            .param("genero", "ROMANCE"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content", hasSize(0)));
        }
    }

    // ─── PUT /livros/{id} ────────────────────────────────────────────────────────

    @Nested
    @DisplayName("PUT /livros/{id}")
    class PutLivro {

        @Test
        @DisplayName("deve atualizar livro existente e retornar 200")
        void deveAtualizarLivro() throws Exception {
            Livro livro = criarLivroNoBanco();

            LivroRequestDTO atualizado = new LivroRequestDTO(
                    "Clean Code - Edição Revisada",
                    "Robert C. Martin",
                    "978-0132350884",
                    2008,
                    GeneroPojo.TECNOLOGIA,
                    false
            );

            mockMvc.perform(put("/livros/{id}", livro.getId())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(atualizado)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.titulo").value("Clean Code - Edição Revisada"))
                    .andExpect(jsonPath("$.disponivel").value(false));
        }

        @Test
        @DisplayName("deve retornar 404 ao atualizar livro inexistente")
        void deveRetornar404AoAtualizarLivroInexistente() throws Exception {
            mockMvc.perform(put("/livros/{id}", "id-inexistente")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(requestValido())))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.codigo").value("LIVRO_NAO_ENCONTRADO"));
        }

        @Test
        @DisplayName("deve retornar 400 ao atualizar com dados inválidos")
        void deveRetornar400AoAtualizarComDadosInvalidos() throws Exception {
            Livro livro = criarLivroNoBanco();

            LivroRequestDTO invalido = new LivroRequestDTO(
                    "", "Autor", "isbn", 2000, GeneroPojo.ROMANCE, true
            );

            mockMvc.perform(put("/livros/{id}", livro.getId())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(invalido)))
                    .andExpect(status().isBadRequest());
        }
    }

    // ─── DELETE /livros/{id} ─────────────────────────────────────────────────────

    @Nested
    @DisplayName("DELETE /livros/{id}")
    class DeleteLivro {

        @Test
        @DisplayName("deve remover livro e retornar 204")
        void deveRemoverLivro() throws Exception {
            Livro livro = criarLivroNoBanco();

            mockMvc.perform(delete("/livros/{id}", livro.getId()))
                    .andExpect(status().isNoContent());

            mockMvc.perform(get("/livros/{id}", livro.getId()))
                    .andExpect(status().isNotFound());
        }

        @Test
        @DisplayName("deve retornar 404 ao remover livro inexistente")
        void deveRetornar404AoRemoverLivroInexistente() throws Exception {
            mockMvc.perform(delete("/livros/{id}", "id-inexistente"))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.codigo").value("LIVRO_NAO_ENCONTRADO"));
        }
    }

    // ─── Helpers ─────────────────────────────────────────────────────────────────

    private Livro criarLivroNoBanco() {
        Livro livro = new Livro();
        livro.setTitulo("Clean Code");
        livro.setAutor("Robert C. Martin");
        livro.setIsbn("978-0132350884");
        livro.setAnoPublicacao(2008);
        livro.setGenero(GeneroPojo.TECNOLOGIA);
        livro.setDisponivel(true);
        return livroRepository.save(livro);
    }
}
