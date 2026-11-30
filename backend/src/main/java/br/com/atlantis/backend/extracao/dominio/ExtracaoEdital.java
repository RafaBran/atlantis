package br.com.atlantis.backend.extracao.dominio;

import br.com.atlantis.backend.edital.dominio.EditalVersao;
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
 * Uma extração feita por IA a partir de uma versão do edital. Nasce como PROPOSTA e só vira
 * APROVADA quando o responsável aprova. O prompt e a resposta bruta ficam guardados para auditoria.
 */
@Entity
@Table(name = "extracao_edital")
public class ExtracaoEdital {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "edital_versao_id", nullable = false)
    private EditalVersao editalVersao;

    @Column(nullable = false, length = 100)
    private String modelo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatusExtracao status;

    @JdbcTypeCode(SqlTypes.LONGVARCHAR)
    @Column(nullable = false)
    private String prompt;

    @JdbcTypeCode(SqlTypes.LONGVARCHAR)
    @Column(name = "resposta_bruta", nullable = false)
    private String respostaBruta;

    @Column(name = "criada_em", nullable = false, updatable = false)
    private Instant criadaEm;

    @Column(name = "aprovada_em")
    private Instant aprovadaEm;

    protected ExtracaoEdital() {
    }

    public ExtracaoEdital(EditalVersao editalVersao, String modelo, String prompt, String respostaBruta) {
        this.editalVersao = editalVersao;
        this.modelo = modelo;
        this.status = StatusExtracao.PROPOSTA;
        this.prompt = prompt;
        this.respostaBruta = respostaBruta;
        this.criadaEm = Instant.now();
    }

    public void aprovar(Instant quando) {
        this.status = StatusExtracao.APROVADA;
        this.aprovadaEm = quando;
    }

    public void descartar() {
        this.status = StatusExtracao.DESCARTADA;
    }

    public Long getId() {
        return id;
    }

    public EditalVersao getEditalVersao() {
        return editalVersao;
    }

    public String getModelo() {
        return modelo;
    }

    public StatusExtracao getStatus() {
        return status;
    }

    public String getPrompt() {
        return prompt;
    }

    public String getRespostaBruta() {
        return respostaBruta;
    }

    public Instant getCriadaEm() {
        return criadaEm;
    }

    public Instant getAprovadaEm() {
        return aprovadaEm;
    }
}
