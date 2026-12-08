package br.com.atlantis.backend.edital.infraestrutura;

import br.com.atlantis.backend.edital.dominio.EditalResumo;
import br.com.atlantis.backend.edital.dominio.EditalVersao;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface EditalVersaoRepository extends JpaRepository<EditalVersao, Long> {

    /** Versões sem o conteúdo binário (a consulta não traz a coluna {@code conteudo}). */
    @Query("""
            select new br.com.atlantis.backend.edital.dominio.EditalResumo(
                e.id, e.numero, e.nomeArquivo, e.tamanhoBytes, e.sha256, e.enviadoEm)
            from EditalVersao e
            where e.preparacao.id = :preparacaoId
            order by e.numero desc
            """)
    List<EditalResumo> listarResumos(@Param("preparacaoId") Long preparacaoId);

    Optional<EditalVersao> findTopByPreparacaoIdOrderByNumeroDesc(Long preparacaoId);

    boolean existsByPreparacaoId(Long preparacaoId);

    Optional<EditalVersao> findByPreparacaoIdAndNumero(Long preparacaoId, Integer numero);

    /** Quantas extrações aprovadas a versão tem. Aprovadas alimentam o conteúdo e não podem ser apagadas. */
    @Query(value = "select count(*) from extracao_edital where edital_versao_id = :versaoId and status = 'APROVADA'",
            nativeQuery = true)
    Number contarExtracoesAprovadas(@Param("versaoId") Long versaoId);
}
