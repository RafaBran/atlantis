package br.com.atlantis.backend.estudo.infraestrutura;

import br.com.atlantis.backend.estudo.dominio.RascunhoEstudo;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface RascunhoEstudoRepository extends JpaRepository<RascunhoEstudo, Long> {

    List<RascunhoEstudo> findAllByVinculoIdOrderByIdDesc(Long vinculoId);

    Optional<RascunhoEstudo> findByIdAndVinculoId(Long id, Long vinculoId);
}
