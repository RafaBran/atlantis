package br.com.atlantis.backend.pratica.dominio;

import br.com.atlantis.backend.catalogo.dominio.VinculoConteudo;
import jakarta.persistence.CascadeType;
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
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/** Questão de prática ligada a um item vinculado. Sugestões da IA só valem depois de aceitas. */
@Entity
@Table(name = "questao")
public class Questao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "vinculo_id", nullable = false)
    private VinculoConteudo vinculo;

    @JdbcTypeCode(SqlTypes.LONGVARCHAR)
    @Column(nullable = false)
    private String enunciado;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TipoQuestao tipo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Origem origem;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private SituacaoQuestao situacao;

    @Column(name = "criada_em", nullable = false, updatable = false)
    private Instant criadaEm;

    @OneToMany(mappedBy = "questao", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("letra ASC")
    private List<AlternativaQuestao> alternativas = new ArrayList<>();

    protected Questao() {
    }

    public Questao(VinculoConteudo vinculo, String enunciado, TipoQuestao tipo, Origem origem,
                   SituacaoQuestao situacao) {
        this.vinculo = vinculo;
        this.enunciado = enunciado;
        this.tipo = tipo;
        this.origem = origem;
        this.situacao = situacao;
        this.criadaEm = Instant.now();
    }

    public void adicionarAlternativa(AlternativaQuestao a) {
        alternativas.add(a);
    }

    public void aceitar() {
        this.situacao = SituacaoQuestao.ACEITA;
    }

    public void descartar() {
        this.situacao = SituacaoQuestao.DESCARTADA;
    }

    public Long getId() {
        return id;
    }

    public VinculoConteudo getVinculo() {
        return vinculo;
    }

    public String getEnunciado() {
        return enunciado;
    }

    public TipoQuestao getTipo() {
        return tipo;
    }

    public Origem getOrigem() {
        return origem;
    }

    public SituacaoQuestao getSituacao() {
        return situacao;
    }

    public Instant getCriadaEm() {
        return criadaEm;
    }

    public List<AlternativaQuestao> getAlternativas() {
        return alternativas;
    }
}
