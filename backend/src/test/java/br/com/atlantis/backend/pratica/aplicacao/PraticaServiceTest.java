package br.com.atlantis.backend.pratica.aplicacao;

import br.com.atlantis.backend.compartilhado.erro.ErroNegocio;
import br.com.atlantis.backend.pratica.aplicacao.PraticaRespostas.AlternativaResposta;
import br.com.atlantis.backend.pratica.dominio.Origem;
import br.com.atlantis.backend.pratica.dominio.Questao;
import br.com.atlantis.backend.pratica.dominio.SituacaoQuestao;
import br.com.atlantis.backend.pratica.dominio.TipoQuestao;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PraticaServiceTest {

    private static Questao nova(TipoQuestao tipo) {
        return new Questao(null, "Enunciado", tipo, Origem.MANUAL, SituacaoQuestao.ACEITA);
    }

    @Test
    void multiplaEscolha_comCincoAlternativasEUmaCorreta_eAceita() {
        Questao q = nova(TipoQuestao.MULTIPLA_ESCOLHA);
        List<AlternativaResposta> alts = List.of(
                new AlternativaResposta("A", "a", false), new AlternativaResposta("B", "b", true),
                new AlternativaResposta("C", "c", false), new AlternativaResposta("D", "d", false),
                new AlternativaResposta("E", "e", false));

        PraticaService.adicionarAlternativasValidas(q, TipoQuestao.MULTIPLA_ESCOLHA, alts);

        assertThat(q.getAlternativas()).hasSize(5);
    }

    @Test
    void multiplaEscolha_comQuatroAlternativas_geraInvalido() {
        Questao q = nova(TipoQuestao.MULTIPLA_ESCOLHA);
        List<AlternativaResposta> alts = List.of(
                new AlternativaResposta("A", "a", true), new AlternativaResposta("B", "b", false),
                new AlternativaResposta("C", "c", false), new AlternativaResposta("D", "d", false));

        assertThatThrownBy(() -> PraticaService.adicionarAlternativasValidas(q, TipoQuestao.MULTIPLA_ESCOLHA, alts))
                .isInstanceOfSatisfying(ErroNegocio.class,
                        e -> assertThat(e.getCategoria()).isEqualTo(ErroNegocio.Categoria.INVALIDO));
    }

    @Test
    void certoErrado_comDuasCorretas_geraInvalido() {
        Questao q = nova(TipoQuestao.CERTO_ERRADO);
        List<AlternativaResposta> alts = List.of(
                new AlternativaResposta("C", "certo", true), new AlternativaResposta("E", "errado", true));

        assertThatThrownBy(() -> PraticaService.adicionarAlternativasValidas(q, TipoQuestao.CERTO_ERRADO, alts))
                .isInstanceOf(ErroNegocio.class);
    }

    @Test
    void certoErrado_comLetrasCorretas_eAceito() {
        Questao q = nova(TipoQuestao.CERTO_ERRADO);
        List<AlternativaResposta> alts = List.of(
                new AlternativaResposta("C", "certo", false), new AlternativaResposta("E", "errado", true));

        PraticaService.adicionarAlternativasValidas(q, TipoQuestao.CERTO_ERRADO, alts);

        assertThat(q.getAlternativas()).hasSize(2);
    }

    @Test
    void texto_vazioGeraInvalido() {
        assertThatThrownBy(() -> PraticaService.texto("   ", "O enunciado", 100))
                .isInstanceOf(ErroNegocio.class);
    }
}
