package br.com.atlantis.backend.pratica.infraestrutura;

import br.com.atlantis.backend.pratica.dominio.Flashcard;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface FlashcardRepository extends JpaRepository<Flashcard, Long> {

    List<Flashcard> findAllByVinculoIdOrderByIdAsc(Long vinculoId);

    Optional<Flashcard> findByIdAndVinculoId(Long id, Long vinculoId);
}
