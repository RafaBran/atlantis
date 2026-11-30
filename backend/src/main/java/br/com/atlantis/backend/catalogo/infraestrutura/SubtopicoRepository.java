package br.com.atlantis.backend.catalogo.infraestrutura;

import br.com.atlantis.backend.catalogo.dominio.Subtopico;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SubtopicoRepository extends JpaRepository<Subtopico, Long> {

    List<Subtopico> findAllByTopicoId(Long topicoId);

    boolean existsByTopicoIdAndNome(Long topicoId, String nome);
}
