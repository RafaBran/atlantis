package br.com.atlantis.backend.pratica.aplicacao;

import br.com.atlantis.backend.extracao.dominio.NivelItem;
import br.com.atlantis.backend.pratica.dominio.Origem;
import br.com.atlantis.backend.pratica.dominio.SituacaoFlashcard;
import br.com.atlantis.backend.pratica.dominio.SituacaoQuestao;
import br.com.atlantis.backend.pratica.dominio.TipoQuestao;

import java.util.List;

/** Respostas da prática de estudo de um item. */
public final class PraticaRespostas {

    private PraticaRespostas() {
    }

    public record FlashcardResposta(Long id, String frente, String verso, Origem origem, SituacaoFlashcard situacao) {
    }

    public record AlternativaResposta(String letra, String texto, boolean correta) {
    }

    public record QuestaoResposta(Long id, String enunciado, TipoQuestao tipo, Origem origem,
                                  SituacaoQuestao situacao, List<AlternativaResposta> alternativas,
                                  int tentativas, int acertos) {
    }

    public record PraticaItem(Long vinculoId, NivelItem nivel, String nome, String caminho,
                              List<FlashcardResposta> flashcards, List<QuestaoResposta> questoes) {
    }

    public record ResultadoTentativa(boolean acertou, String letraCorreta) {
    }
}
