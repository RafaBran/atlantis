package br.com.atlantis.backend.painel.aplicacao;

import br.com.atlantis.backend.cadastro.dominio.Modalidade;

import java.time.Instant;
import java.util.List;

/** Respostas da tela operacional da preparação. */
public final class PainelRespostas {

    private PainelRespostas() {
    }

    public record PreparacaoResumo(Long id,
                                   Long cargoId, String cargo,
                                   Long concursoId, String concurso,
                                   Long orgaoId, String orgao,
                                   Modalidade modalidade,
                                   br.com.atlantis.backend.cadastro.dominio.CorPreparacao cor,
                                   Instant criadaEm) {
    }

    public record ContagemConteudos(int disciplinas, int topicos, int subtopicos, int total) {
    }

    /** Um cargo do mesmo concurso. Se não tiver preparação, {@code preparacaoId} é nulo. */
    public record CargoPainel(Long cargoId, String nome, Long preparacaoId, boolean atual) {
    }

    public record PainelResposta(PreparacaoResumo preparacao,
                                 String situacao,
                                 ContagemConteudos conteudos,
                                 List<CargoPainel> cargos,
                                 List<String> proximasAcoes) {
    }
}
