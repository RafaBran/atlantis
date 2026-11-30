package br.com.atlantis.backend.catalogo.infraestrutura;

import br.com.atlantis.backend.catalogo.dominio.Topico;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TopicoRepository extends JpaRepository<Topico, Long> {

    List<Topico> findAllByDisciplinaId(Long disciplinaId);

    boolean existsByDisciplinaIdAndNome(Long disciplinaId, String nome);
}
