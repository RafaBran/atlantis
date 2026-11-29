package br.com.atlantis.backend.cadastro.infraestrutura;

import br.com.atlantis.backend.cadastro.dominio.*;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CargoRepository extends JpaRepository<Cargo, Long> {

    List<Cargo> findAllByConcursoId(Long concursoId);

    boolean existsByConcursoIdAndNome(Long concursoId, String nome);
}
