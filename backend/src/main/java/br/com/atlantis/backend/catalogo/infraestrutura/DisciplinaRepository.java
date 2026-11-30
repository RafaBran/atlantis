package br.com.atlantis.backend.catalogo.infraestrutura;

import br.com.atlantis.backend.catalogo.dominio.Disciplina;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DisciplinaRepository extends JpaRepository<Disciplina, Long> {

    boolean existsByNome(String nome);
}
