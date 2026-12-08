package br.com.atlantis.backend.extracao.aplicacao;

import br.com.atlantis.backend.compartilhado.erro.ErroNegocio;
import br.com.atlantis.backend.extracao.dominio.Escopo;
import tools.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Regras de validação da resposta da IA. Não chamam a API: a resposta é tratada como dado não confiável. */
class ExtracaoServiceTest {

    private final ExtracaoService service = new ExtracaoService(
            null, null, null, null, null, null, null, new ObjectMapper(), null);

    @Test
    void interpretar_jsonValido_devolveDisciplinasComHierarquia() {
        String json = """
                {"disciplinas":[
                  {"nome":"Ecologia","texto_original":"Ecologia geral","pagina":3,"escopo":"COMUM",
                   "topicos":[{"nome":"Ciclos","pagina":4,"subtopicos":[{"nome":"Carbono","pagina":4}]}]}
                ]}
                """;

        ExtracaoService.Raiz raiz = service.interpretar(json);

        assertThat(raiz.disciplinas()).hasSize(1);
        assertThat(raiz.disciplinas().get(0).topicos().get(0).subtopicos()).hasSize(1);
        assertThat(raiz.disciplinas().get(0).textoOriginal()).isEqualTo("Ecologia geral");
    }

    @Test
    void interpretar_jsonMalformado_geraErroDeServicoExterno() {
        assertCategoria(() -> service.interpretar("{isto não é json"),
                ErroNegocio.Categoria.SERVICO_EXTERNO);
    }

    @Test
    void interpretar_semDisciplinas_geraErroDeServicoExterno() {
        assertCategoria(() -> service.interpretar("{\"disciplinas\":[]}"),
                ErroNegocio.Categoria.SERVICO_EXTERNO);
    }

    @Test
    void escopoDe_aceitaValoresConhecidosEmQualquerCaixa() {
        assertThat(ExtracaoService.escopoDe("comum")).isEqualTo(Escopo.COMUM);
        assertThat(ExtracaoService.escopoDe(" ESPECIFICO ")).isEqualTo(Escopo.ESPECIFICO);
    }

    @Test
    void escopoDe_valorDesconhecidoOuAusente_geraErro() {
        assertCategoria(() -> ExtracaoService.escopoDe("talvez"), ErroNegocio.Categoria.SERVICO_EXTERNO);
        assertCategoria(() -> ExtracaoService.escopoDe(null), ErroNegocio.Categoria.SERVICO_EXTERNO);
    }

    @Test
    void paginaValida_foraDoIntervaloViraNula() {
        assertThat(ExtracaoService.paginaValida(null, 10)).isNull();
        assertThat(ExtracaoService.paginaValida(0, 10)).isNull();
        assertThat(ExtracaoService.paginaValida(11, 10)).isNull();
        assertThat(ExtracaoService.paginaValida(10, 10)).isEqualTo(10);
    }

    @Test
    void montarTexto_marcaCadaPagina() {
        String texto = ExtracaoService.montarTexto(List.of("primeira", "segunda"));

        assertThat(texto).contains("[PÁGINA 1]").contains("[PÁGINA 2]").contains("segunda");
    }

    @Test
    void normalizarNome_vazioGeraErro_eLimitaTamanho() {
        assertCategoria(() -> ExtracaoService.normalizarNome("   "), ErroNegocio.Categoria.SERVICO_EXTERNO);
        assertThat(ExtracaoService.normalizarNome("x".repeat(500))).hasSize(ExtracaoService.TAMANHO_NOME);
    }

    @Test
    void contarFilhos_contaTopicosESubtopicos() {
        ExtracaoService.Raiz raiz = service.interpretar("""
                {"disciplinas":[{"nome":"A","escopo":"COMUM","topicos":[
                  {"nome":"T1","subtopicos":[{"nome":"S1"},{"nome":"S2"}]},
                  {"nome":"T2"}]}]}
                """);

        assertThat(ExtracaoService.contarFilhos(raiz.disciplinas().get(0))).isEqualTo(4);
    }

    private static void assertCategoria(Runnable acao, ErroNegocio.Categoria esperada) {
        assertThatThrownBy(acao::run)
                .isInstanceOfSatisfying(ErroNegocio.class,
                        e -> assertThat(e.getCategoria()).isEqualTo(esperada));
    }
}
