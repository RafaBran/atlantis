package br.com.atlantis.backend.pratica.dominio;

import br.com.atlantis.backend.catalogo.dominio.VinculoConteudo;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.Instant;

/** Cartão de estudo (frente e verso) ligado a um item vinculado. */
@Entity
@Table(name = "flashcard")
public class Flashcard {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "vinculo_id", nullable = false)
    private VinculoConteudo vinculo;

    @Column(nullable = false, length = 500)
    private String frente;

    @Column(nullable = false, length = 1000)
    private String verso;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Origem origem;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private SituacaoFlashcard situacao;

    @Column(name = "criado_em", nullable = false, updatable = false)
    private Instant criadoEm;

    protected Flashcard() {
    }

    public Flashcard(VinculoConteudo vinculo, String frente, String verso, Origem origem, SituacaoFlashcard situacao) {
        this.vinculo = vinculo;
        this.frente = frente;
        this.verso = verso;
        this.origem = origem;
        this.situacao = situacao;
        this.criadoEm = Instant.now();
    }

    public void aceitar() {
        this.situacao = SituacaoFlashcard.ACEITO;
    }

    public void descartar() {
        this.situacao = SituacaoFlashcard.DESCARTADO;
    }

    public Long getId() {
        return id;
    }

    public VinculoConteudo getVinculo() {
        return vinculo;
    }

    public String getFrente() {
        return frente;
    }

    public String getVerso() {
        return verso;
    }

    public Origem getOrigem() {
        return origem;
    }

    public SituacaoFlashcard getSituacao() {
        return situacao;
    }

    public Instant getCriadoEm() {
        return criadoEm;
    }
}
