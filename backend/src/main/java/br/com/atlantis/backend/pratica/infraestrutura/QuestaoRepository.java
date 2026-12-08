package br.com.atlantis.backend.pratica.infraestrutura;

import br.com.atlantis.backend.pratica.dominio.Questao;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface QuestaoRepository extends JpaRepository<Questao, Long> {

    List<Questao> findAllByVinculoIdOrderByIdAsc(Long vinculoId);

    Optional<Questao> findByIdAndVinculoId(Long id, Long vinculoId);
}
