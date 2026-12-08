package br.com.atlantis.backend.extracao.infraestrutura;

import br.com.atlantis.backend.extracao.dominio.OcorrenciaEdital;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface OcorrenciaEditalRepository extends JpaRepository<OcorrenciaEdital, Long> {

    List<OcorrenciaEdital> findAllByItemCatalogoNivelAndItemCatalogoIdIn(
            br.com.atlantis.backend.extracao.dominio.NivelItem nivel, java.util.Collection<Long> ids);


    List<OcorrenciaEdital> findAllByExtracaoIdOrderByOrdemAsc(Long extracaoId);

    List<OcorrenciaEdital> findAllByPreparacaoIdAndSituacao(
            Long preparacaoId, br.com.atlantis.backend.extracao.dominio.SituacaoOcorrencia situacao);
}
