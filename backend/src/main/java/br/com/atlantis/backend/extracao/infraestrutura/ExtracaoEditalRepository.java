package br.com.atlantis.backend.extracao.infraestrutura;

import br.com.atlantis.backend.extracao.dominio.ExtracaoEdital;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ExtracaoEditalRepository extends JpaRepository<ExtracaoEdital, Long> {

    List<ExtracaoEdital> findAllByEditalVersaoPreparacaoIdOrderByIdDesc(Long preparacaoId);
}
