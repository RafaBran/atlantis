package br.com.atlantis.backend.edital.dominio;

import br.com.atlantis.backend.cadastro.dominio.Preparacao;
import jakarta.persistence.Column;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.Instant;

/**
 * Uma versão do edital de uma preparação. O PDF fica no próprio banco, em {@code conteudo}.
 * Versões não são alteradas nem apagadas: cada envio cria uma nova.
 */
@Entity
@Table(name = "edital_versao")
public class EditalVersao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "preparacao_id", nullable = false)
    private Preparacao preparacao;

    @Column(nullable = false)
    private Integer numero;

    @Column(name = "nome_arquivo", nullable = false, length = 255)
    private String nomeArquivo;

    @Column(name = "tamanho_bytes", nullable = false)
    private Long tamanhoBytes;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(nullable = false, length = 64)
    private String sha256;

    @Column(nullable = false)
    private byte[] conteudo;

    @Column(name = "enviado_em", nullable = false, updatable = false)
    private Instant enviadoEm;

    protected EditalVersao() {
    }

    public EditalVersao(Preparacao preparacao, int numero, String nomeArquivo,
                        byte[] conteudo, String sha256) {
        this.preparacao = preparacao;
        this.numero = numero;
        this.nomeArquivo = nomeArquivo;
        this.conteudo = conteudo;
        this.tamanhoBytes = (long) conteudo.length;
        this.sha256 = sha256;
        this.enviadoEm = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public Preparacao getPreparacao() {
        return preparacao;
    }

    public Integer getNumero() {
        return numero;
    }

    public String getNomeArquivo() {
        return nomeArquivo;
    }

    public Long getTamanhoBytes() {
        return tamanhoBytes;
    }

    public String getSha256() {
        return sha256;
    }

    public byte[] getConteudo() {
        return conteudo;
    }

    public Instant getEnviadoEm() {
        return enviadoEm;
    }
}
