package br.com.atlantis.backend.cadastro.dominio;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "concurso")
public class Concurso {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "orgao_id", nullable = false)
    private Orgao orgao;

    // Opcional: o concurso pode existir sem banca.
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "banca_id")
    private Banca banca;

    @Column(nullable = false, length = 200)
    private String nome;

    @Column(name = "criado_em", nullable = false, updatable = false)
    private Instant criadoEm;

    protected Concurso() {
    }

    public Concurso(Orgao orgao, Banca banca, String nome) {
        this.orgao = orgao;
        this.banca = banca;
        this.nome = nome;
        this.criadoEm = Instant.now();
    }

    public Long getId() {
        return id;
    }

    /** Troca o nome. Afeta todas as preparações dos cargos deste concurso. */
    public void renomear(String nome) {
        this.nome = nome;
    }

    public Orgao getOrgao() {
        return orgao;
    }

    public Banca getBanca() {
        return banca;
    }

    public String getNome() {
        return nome;
    }

    public Instant getCriadoEm() {
        return criadoEm;
    }
}
