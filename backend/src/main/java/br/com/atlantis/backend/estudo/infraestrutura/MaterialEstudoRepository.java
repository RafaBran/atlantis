package br.com.atlantis.backend.estudo.infraestrutura;

import br.com.atlantis.backend.estudo.dominio.MaterialEstudo;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface MaterialEstudoRepository extends JpaRepository<MaterialEstudo, Long> {

    List<MaterialEstudo> findAllByVinculoIdOrderByIdAsc(Long vinculoId);

    Optional<MaterialEstudo> findByIdAndVinculoId(Long id, Long vinculoId);
}
