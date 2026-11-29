package br.com.atlantis.backend.cadastro.infraestrutura;

import br.com.atlantis.backend.cadastro.dominio.*;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ConcursoRepository extends JpaRepository<Concurso, Long> {

    List<Concurso> findAllByOrgaoId(Long orgaoId);

    boolean existsByOrgaoIdAndNome(Long orgaoId, String nome);
}
