package br.com.atlantis.backend.cadastro.infraestrutura;

import br.com.atlantis.backend.cadastro.dominio.Preparacao;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PreparacaoRepository extends JpaRepository<Preparacao, Long> {

    boolean existsByCargoId(Long cargoId);

    List<Preparacao> findAllByCargoConcursoId(Long concursoId);
}
