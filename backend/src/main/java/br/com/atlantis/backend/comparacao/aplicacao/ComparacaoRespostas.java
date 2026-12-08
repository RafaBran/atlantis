package br.com.atlantis.backend.comparacao.aplicacao;

import br.com.atlantis.backend.extracao.dominio.Escopo;
import br.com.atlantis.backend.extracao.dominio.NivelItem;
import br.com.atlantis.backend.extracao.dominio.SituacaoOcorrencia;

import java.util.List;

/** Respostas da comparação do edital com o catálogo. */
public final class ComparacaoRespostas {

    private ComparacaoRespostas() {
    }

    /** Item do catálogo que tem o mesmo nome e nível. Sugestão: nunca vincula sozinha. */
    public record Candidato(Long id, NivelItem nivel, String nome, String caminho) {
    }

    public record ItemComparacao(Long id, NivelItem nivel, String nome, String caminho,
                                 Integer pagina, Escopo escopo, String cargo,
                                 SituacaoOcorrencia situacao, boolean podeResolver,
                                 Long itemCatalogoId, NivelItem itemCatalogoNivel,
                                 List<Candidato> candidatos) {
    }

    /** Item que a preparação já tem vinculado (plano de estudos antes do edital). */
    public record ItemPlano(Long vinculoId, NivelItem nivel, String nome, String caminho) {
    }

    /**
     * Confronto do plano da preparação com o edital aprovado.
     * confirmados: confirmado por uma ocorrência já vinculada ao mesmo item.
     * conferir: há ocorrência com o mesmo nome, ainda sem decisão de correspondência.
     * naoConstam: não aparece no edital aprovado.
     */
    public record ResumoPlano(List<ItemPlano> confirmados, List<ItemPlano> conferir, List<ItemPlano> naoConstam) {
    }

    public record ComparacaoPreparacao(Long extracaoId, Integer numeroVersaoEdital,
                                       List<ItemComparacao> itens, ResumoPlano resumo) {
    }
}
