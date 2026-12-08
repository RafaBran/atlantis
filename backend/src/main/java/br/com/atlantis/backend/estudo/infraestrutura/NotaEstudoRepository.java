package br.com.atlantis.backend.estudo.infraestrutura;

import br.com.atlantis.backend.estudo.dominio.NotaEstudo;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface NotaEstudoRepository extends JpaRepository<NotaEstudo, Long> {

    Optional<NotaEstudo> findByVinculoId(Long vinculoId);
}
