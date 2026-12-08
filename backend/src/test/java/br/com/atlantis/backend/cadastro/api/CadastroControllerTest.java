package br.com.atlantis.backend.cadastro.api;

import br.com.atlantis.backend.cadastro.aplicacao.CadastroConsultaService;
import br.com.atlantis.backend.cadastro.aplicacao.CadastroRespostas;
import br.com.atlantis.backend.cadastro.aplicacao.CadastroService;
import br.com.atlantis.backend.cadastro.dominio.Orgao;
import br.com.atlantis.backend.compartilhado.erro.ErroNegocio;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(CadastroController.class)
class CadastroControllerTest {

    @Autowired
    MockMvc mvc;

    @MockitoBean
    CadastroService cadastro;

    @MockitoBean
    CadastroConsultaService consultas;

    @Test
    void listarOrgaos_retorna200ComLista() throws Exception {
        when(consultas.listarOrgaos()).thenReturn(List.of(
                new CadastroRespostas.NomeResponse(1L, "SANEAGO")));

        mvc.perform(get("/api/orgaos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].nome").value("SANEAGO"));
    }

    @Test
    void criarOrgao_nomeValido_retorna201() throws Exception {
        when(cadastro.criarOrgao(anyString())).thenReturn(new Orgao("SANEAGO"));

        mvc.perform(post("/api/orgaos")
                        .contentType("application/json")
                        .content("{\"nome\":\"SANEAGO\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.nome").value("SANEAGO"));
    }

    @Test
    void criarOrgao_nomeVazio_retorna400ComMensagemDaRegra() throws Exception {
        when(cadastro.criarOrgao(any())).thenThrow(
                ErroNegocio.invalido("O nome do órgão é obrigatório."));

        mvc.perform(post("/api/orgaos")
                        .contentType("application/json")
                        .content("{\"nome\":\"   \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("O nome do órgão é obrigatório."));
    }

    @Test
    void criarPreparacao_cargoJaTemPreparacao_retorna409() throws Exception {
        when(cadastro.criarPreparacao(any(), any(), any())).thenThrow(
                ErroNegocio.conflito("Este cargo já possui uma preparação."));

        mvc.perform(post("/api/preparacoes")
                        .contentType("application/json")
                        .content("{\"cargoId\":3,\"modalidade\":\"PRE_EDITAL\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    void criarPreparacao_modalidadeInvalida_retorna400() throws Exception {
        mvc.perform(post("/api/preparacoes")
                        .contentType("application/json")
                        .content("{\"cargoId\":3,\"modalidade\":\"INVALIDA\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void naoEncontrado_retorna404ComMensagem() throws Exception {
        when(consultas.listarCargos(99L)).thenThrow(
                ErroNegocio.naoEncontrado("Concurso não encontrado."));

        mvc.perform(get("/api/concursos/99/cargos"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Concurso não encontrado."));
    }

    @Test
    void preparacaoPorId_existente_retorna200() throws Exception {
        when(consultas.preparacaoPorId(7L)).thenReturn(new CadastroRespostas.PreparacaoResponse(
                7L, 3L, "Biólogo", 2L, "Concurso 2026", 1L, "SANEAGO",
                br.com.atlantis.backend.cadastro.dominio.Modalidade.PRE_EDITAL,
                br.com.atlantis.backend.cadastro.dominio.CorPreparacao.OCEANO, java.time.Instant.now()));

        mvc.perform(get("/api/preparacoes/7"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cargo").value("Biólogo"));
    }

    @Test
    void preparacaoPorId_inexistente_retorna404() throws Exception {
        when(consultas.preparacaoPorId(99L)).thenThrow(
                ErroNegocio.naoEncontrado("Preparação não encontrada."));

        mvc.perform(get("/api/preparacoes/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Preparação não encontrada."));
    }
}
