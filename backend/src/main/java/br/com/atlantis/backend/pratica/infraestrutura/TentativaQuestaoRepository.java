package br.com.atlantis.backend.pratica.infraestrutura;

import br.com.atlantis.backend.pratica.dominio.TentativaQuestao;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TentativaQuestaoRepository extends JpaRepository<TentativaQuestao, Long> {

    List<TentativaQuestao> findAllByQuestaoId(Long questaoId);
}
