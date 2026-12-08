package br.com.atlantis.backend.extracao.dominio;

import br.com.atlantis.backend.edital.dominio.EditalVersao;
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

/** Cargo identificado no texto de uma versão do edital. */
@Entity
@Table(name = "cargo_edital")
public class CargoEdital {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "edital_versao_id", nullable = false)
    private EditalVersao editalVersao;

    @Column(nullable = false, length = 200)
    private String nome;

    @Column(nullable = false)
    private int ordem;

    @Column(name = "identificado_em", nullable = false, updatable = false)
    private Instant identificadoEm;

    protected CargoEdital() {
    }

    public CargoEdital(EditalVersao editalVersao, String nome, int ordem) {
        this.editalVersao = editalVersao;
        this.nome = nome;
        this.ordem = ordem;
        this.identificadoEm = Instant.now();
    }

    public String getNome() {
        return nome;
    }
}
