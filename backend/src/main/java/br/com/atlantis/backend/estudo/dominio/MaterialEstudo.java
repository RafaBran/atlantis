package br.com.atlantis.backend.estudo.dominio;

import br.com.atlantis.backend.catalogo.dominio.VinculoConteudo;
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

/** Material de estudo (link externo) ligado a um item vinculado. */
@Entity
@Table(name = "material_estudo")
public class MaterialEstudo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "vinculo_id", nullable = false)
    private VinculoConteudo vinculo;

    @Column(nullable = false, length = 200)
    private String titulo;

    @Column(nullable = false, length = 2000)
    private String url;

    @Column(length = 1000)
    private String observacao;

    @Column(name = "criado_em", nullable = false, updatable = false)
    private Instant criadoEm;

    protected MaterialEstudo() {
    }

    public MaterialEstudo(VinculoConteudo vinculo, String titulo, String url, String observacao) {
        this.vinculo = vinculo;
        this.titulo = titulo;
        this.url = url;
        this.observacao = observacao;
        this.criadoEm = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public String getTitulo() {
        return titulo;
    }

    public String getUrl() {
        return url;
    }

    public String getObservacao() {
        return observacao;
    }

    public Instant getCriadoEm() {
        return criadoEm;
    }
}
