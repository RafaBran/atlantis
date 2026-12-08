package br.com.atlantis.backend.extracao.infraestrutura;

import br.com.atlantis.backend.extracao.dominio.ExtracaoEdital;
import br.com.atlantis.backend.extracao.dominio.StatusExtracao;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ExtracaoEditalRepository extends JpaRepository<ExtracaoEdital, Long> {

    List<ExtracaoEdital> findAllByEditalVersaoPreparacaoIdOrderByIdDesc(Long preparacaoId);

    Optional<ExtracaoEdital> findFirstByEditalVersaoPreparacaoIdAndStatusOrderByAprovadaEmDesc(
            Long preparacaoId, StatusExtracao status);
}
