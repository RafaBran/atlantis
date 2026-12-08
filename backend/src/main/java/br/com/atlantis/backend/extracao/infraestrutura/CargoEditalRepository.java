package br.com.atlantis.backend.extracao.infraestrutura;

import br.com.atlantis.backend.extracao.dominio.CargoEdital;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CargoEditalRepository extends JpaRepository<CargoEdital, Long> {

    List<CargoEdital> findAllByEditalVersaoIdOrderByOrdemAsc(Long editalVersaoId);

    void deleteAllByEditalVersaoId(Long editalVersaoId);
}
