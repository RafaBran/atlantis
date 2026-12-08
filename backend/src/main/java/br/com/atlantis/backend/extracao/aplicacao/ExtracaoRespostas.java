package br.com.atlantis.backend.extracao.aplicacao;

import br.com.atlantis.backend.extracao.dominio.Escopo;
import br.com.atlantis.backend.extracao.dominio.NivelItem;
import br.com.atlantis.backend.extracao.dominio.StatusExtracao;

import java.time.Instant;
import java.util.List;

/** Respostas da extração. Não expõem o prompt nem a resposta bruta (usados só para auditoria). */
public final class ExtracaoRespostas {

    private ExtracaoRespostas() {
    }

    public record ExtracaoResumo(Long id, Long editalVersaoId, int numeroVersao, StatusExtracao status,
                                 String modelo, Instant criadaEm, Instant aprovadaEm) {
    }

    public record NoItem(Long id, NivelItem nivel, String nome, String textoOriginal,
                         Integer pagina, Escopo escopo, String cargo, List<NoItem> filhos) {
    }

    /** Estrutura de referência da preparação: a última extração aprovada (vazia se não houver). */
    public record OcorrenciasPreparacao(Long extracaoId, Integer numeroVersaoEdital,
                                        Instant aprovadaEm, List<NoItem> disciplinas) {
    }

    public record ExtracaoDetalhe(Long id, StatusExtracao status, String modelo,
                                  int numeroVersaoEdital, String nomeArquivo,
                                  Instant criadaEm, Instant aprovadaEm,
                                  List<NoItem> disciplinas) {
    }
}
