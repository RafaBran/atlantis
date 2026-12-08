package br.com.atlantis.backend.estudo.dominio;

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
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;

/**
 * Rascunho gerado por IA sobre um item. Não é conteúdo oficial: só vira anotação se o
 * responsável aceitar, e fica sempre identificado como gerado por IA.
 */
@Entity
@Table(name = "rascunho_estudo")
public class RascunhoEstudo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "vinculo_id", nullable = false)
    private VinculoConteudo vinculo;

    @JdbcTypeCode(SqlTypes.LONGVARCHAR)
    @Column(nullable = false)
    private String texto;

    @Column(nullable = false, length = 100)
    private String modelo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private SituacaoRascunho situacao = SituacaoRascunho.GERADO;

    @Column(name = "gerado_em", nullable = false, updatable = false)
    private Instant geradoEm;

    @Column(name = "decidido_em")
    private Instant decididoEm;

    protected RascunhoEstudo() {
    }

    public RascunhoEstudo(VinculoConteudo vinculo, String texto, String modelo) {
        this.vinculo = vinculo;
        this.texto = texto;
        this.modelo = modelo;
        this.geradoEm = Instant.now();
    }

    public void aceitar() {
        this.situacao = SituacaoRascunho.ACEITO;
        this.decididoEm = Instant.now();
    }

    public void descartar() {
        this.situacao = SituacaoRascunho.DESCARTADO;
        this.decididoEm = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public String getTexto() {
        return texto;
    }

    public String getModelo() {
        return modelo;
    }

    public SituacaoRascunho getSituacao() {
        return situacao;
    }

    public Instant getGeradoEm() {
        return geradoEm;
    }

    public Instant getDecididoEm() {
        return decididoEm;
    }
}
