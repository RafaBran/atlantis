package br.com.atlantis.backend.catalogo.infraestrutura;

import br.com.atlantis.backend.catalogo.dominio.VinculoConteudo;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface VinculoConteudoRepository extends JpaRepository<VinculoConteudo, Long> {

    List<VinculoConteudo> findAllByDisciplinaIdIn(java.util.Collection<Long> ids);

    List<VinculoConteudo> findAllByTopicoIdIn(java.util.Collection<Long> ids);

    List<VinculoConteudo> findAllBySubtopicoIdIn(java.util.Collection<Long> ids);


    List<VinculoConteudo> findAllByPreparacaoIdOrderByIdAsc(Long preparacaoId);

    Optional<VinculoConteudo> findByIdAndPreparacaoId(Long id, Long preparacaoId);

    List<VinculoConteudo> findAllByProximaRevisaoLessThanEqualOrderByProximaRevisaoAsc(LocalDate data);

    boolean existsByPreparacaoIdAndDisciplinaId(Long preparacaoId, Long disciplinaId);

    boolean existsByPreparacaoIdAndTopicoId(Long preparacaoId, Long topicoId);

    boolean existsByPreparacaoIdAndSubtopicoId(Long preparacaoId, Long subtopicoId);
}
