package br.com.atlantis.backend.cadastro.infraestrutura;

import br.com.atlantis.backend.cadastro.dominio.*;

import org.springframework.data.jpa.repository.JpaRepository;

public interface OrgaoRepository extends JpaRepository<Orgao, Long> {

    boolean existsByNome(String nome);
}
