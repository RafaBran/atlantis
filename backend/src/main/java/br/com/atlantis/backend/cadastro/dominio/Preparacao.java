package br.com.atlantis.backend.cadastro.dominio;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "preparacao")
public class Preparacao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Uma preparação por cargo (regra D13, garantida também pelo UNIQUE no banco).
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cargo_id", nullable = false, unique = true)
    private Cargo cargo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Modalidade modalidade;

    @jakarta.persistence.Enumerated(jakarta.persistence.EnumType.STRING)
    @jakarta.persistence.Column(nullable = false, length = 20)
    private CorPreparacao cor;

    @Column(name = "criada_em", nullable = false, updatable = false)
    private Instant criadaEm;

    protected Preparacao() {
    }

    public Preparacao(Cargo cargo, Modalidade modalidade) {
        this(cargo, modalidade, CorPreparacao.OCEANO);
    }

    public Preparacao(Cargo cargo, Modalidade modalidade, CorPreparacao cor) {
        this.cargo = cargo;
        this.modalidade = modalidade;
        this.cor = cor;
        this.criadaEm = Instant.now();
    }

    /** Altera os dados editáveis da preparação. */
    public void alterarDados(Modalidade modalidade, CorPreparacao cor) {
        this.modalidade = modalidade;
        this.cor = cor;
    }

    public CorPreparacao getCor() {
        return cor;
    }

    public Long getId() {
        return id;
    }

    public Cargo getCargo() {
        return cargo;
    }

    public Modalidade getModalidade() {
        return modalidade;
    }

    public Instant getCriadaEm() {
        return criadaEm;
    }
}
