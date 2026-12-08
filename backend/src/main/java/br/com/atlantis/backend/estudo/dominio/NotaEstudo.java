package br.com.atlantis.backend.estudo.dominio;

import br.com.atlantis.backend.catalogo.dominio.VinculoConteudo;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;

/** Anotações do responsável sobre um item vinculado (uma por vínculo). */
@Entity
@Table(name = "nota_estudo")
public class NotaEstudo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "vinculo_id", nullable = false, unique = true)
    private VinculoConteudo vinculo;

    @JdbcTypeCode(SqlTypes.LONGVARCHAR)
    @Column(nullable = false)
    private String texto;

    @Column(name = "atualizado_em", nullable = false)
    private Instant atualizadoEm;

    protected NotaEstudo() {
    }

    public NotaEstudo(VinculoConteudo vinculo, String texto) {
        this.vinculo = vinculo;
        this.texto = texto;
        this.atualizadoEm = Instant.now();
    }

    public void substituirTexto(String novoTexto) {
        this.texto = novoTexto;
        this.atualizadoEm = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public String getTexto() {
        return texto;
    }

    public Instant getAtualizadoEm() {
        return atualizadoEm;
    }
}
