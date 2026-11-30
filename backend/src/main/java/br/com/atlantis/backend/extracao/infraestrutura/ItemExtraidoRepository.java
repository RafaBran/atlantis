package br.com.atlantis.backend.extracao.infraestrutura;

import br.com.atlantis.backend.extracao.dominio.ItemExtraido;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ItemExtraidoRepository extends JpaRepository<ItemExtraido, Long> {

    List<ItemExtraido> findAllByExtracaoIdOrderByOrdemAsc(Long extracaoId);

    Optional<ItemExtraido> findByIdAndExtracaoId(Long id, Long extracaoId);
}
