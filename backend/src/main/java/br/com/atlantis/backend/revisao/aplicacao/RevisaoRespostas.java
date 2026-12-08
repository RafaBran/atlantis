package br.com.atlantis.backend.revisao.aplicacao;

import java.time.LocalDate;

/** Respostas da revisão espaçada. */
public final class RevisaoRespostas {

    private RevisaoRespostas() {
    }

    /** Item com revisão devida até a data consultada. "atrasada" indica data anterior a hoje. */
    public record ItemRevisao(Long vinculoId, Long preparacaoId, String cargo, String nome, String caminho,
                              LocalDate proximaRevisao, boolean atrasada) {
    }

    public record ResultadoRevisao(Long vinculoId, LocalDate proximaRevisao) {
    }
}
