package br.com.atlantis.backend.cadastro.infraestrutura;

import br.com.atlantis.backend.cadastro.dominio.*;

import org.springframework.data.jpa.repository.JpaRepository;

public interface PreparacaoRepository extends JpaRepository<Preparacao, Long> {

    boolean existsByCargoId(Long cargoId);
}
