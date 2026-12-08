package br.com.atlantis.backend.comparacao.aplicacao;

import br.com.atlantis.backend.cadastro.dominio.CorPreparacao;
import br.com.atlantis.backend.extracao.dominio.NivelItem;
import br.com.atlantis.backend.extracao.dominio.SituacaoOcorrencia;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * De quais preparações (cargo e concurso) cada item do catálogo veio: as ocorrências do edital
 * já resolvidas na comparação apontam para o item. Um item pode vir de várias preparações.
 */
@Service
public class OrigemCatalogoService {

    public record PreparacaoOrigem(Long preparacaoId, String rotulo, CorPreparacao cor) {
    }

    public record OrigemItem(NivelItem nivel, Long itemId, List<PreparacaoOrigem> preparacoes) {
    }

    private final EntityManager em;

    public OrigemCatalogoService(EntityManager em) {
        this.em = em;
    }

    @Transactional(readOnly = true)
    public List<OrigemItem> listar() {
        List<Object[]> linhas = em.createQuery("""
                        select o.itemCatalogoNivel, o.itemCatalogoId, p.id, cg.nome, c.nome, p.cor
                        from OcorrenciaEdital o
                        join o.preparacao p
                        join p.cargo cg
                        join cg.concurso c
                        where o.situacao = :situacao and o.itemCatalogoId is not null
                        order by p.id
                        """, Object[].class)
                .setParameter("situacao", SituacaoOcorrencia.RESOLVIDA)
                .getResultList();

        Map<String, OrigemItem> porItem = new LinkedHashMap<>();
        Map<String, List<PreparacaoOrigem>> preparacoes = new LinkedHashMap<>();
        for (Object[] l : linhas) {
            NivelItem nivel = (NivelItem) l[0];
            Long itemId = (Long) l[1];
            String chave = nivel + ":" + itemId;
            List<PreparacaoOrigem> lista = preparacoes.computeIfAbsent(chave, k -> new ArrayList<>());
            Long preparacaoId = (Long) l[2];
            if (lista.stream().noneMatch(p -> p.preparacaoId().equals(preparacaoId))) {
                String rotulo = l[3] + " · " + l[4];
                lista.add(new PreparacaoOrigem(preparacaoId, rotulo, (CorPreparacao) l[5]));
            }
            porItem.putIfAbsent(chave, new OrigemItem(nivel, itemId, lista));
        }
        return List.copyOf(porItem.values());
    }
}
