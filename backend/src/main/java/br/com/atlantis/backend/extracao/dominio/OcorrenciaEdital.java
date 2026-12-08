package br.com.atlantis.backend.extracao.dominio;

import br.com.atlantis.backend.cadastro.dominio.Preparacao;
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
 * Um item do edital aprovado, ligado à preparação. É uma cópia do item da extração aprovada,
 * com o texto original do edital. Não é item do catálogo: o catálogo só é usado por escolha
 * explícita do responsável.
 */
@Entity
@Table(name = "ocorrencia_edital")
public class OcorrenciaEdital {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "preparacao_id", nullable = false)
    private Preparacao preparacao;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "extracao_id", nullable = false)
    private ExtracaoEdital extracao;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "pai_id")
    private OcorrenciaEdital pai;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private NivelItem nivel;

    @Column(nullable = false, length = 200)
    private String nome;

    @JdbcTypeCode(SqlTypes.LONGVARCHAR)
    @Column(name = "texto_original")
    private String textoOriginal;

    private Integer pagina;

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private Escopo escopo;

    @Column(length = 200)
    private String cargo;

    @Column(nullable = false)
    private Integer ordem;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private SituacaoOcorrencia situacao = SituacaoOcorrencia.PENDENTE;

    @Enumerated(EnumType.STRING)
    @Column(name = "item_catalogo_nivel", length = 20)
    private NivelItem itemCatalogoNivel;

    @Column(name = "item_catalogo_id")
    private Long itemCatalogoId;

    @Column(name = "criada_em", nullable = false, updatable = false)
    private Instant criadaEm;

    protected OcorrenciaEdital() {
    }

    public OcorrenciaEdital(Preparacao preparacao, ExtracaoEdital extracao, OcorrenciaEdital pai,
                            NivelItem nivel, String nome, String textoOriginal, Integer pagina,
                            Escopo escopo, String cargo, int ordem) {
        this.preparacao = preparacao;
        this.extracao = extracao;
        this.pai = pai;
        this.nivel = nivel;
        this.nome = nome;
        this.textoOriginal = textoOriginal;
        this.pagina = pagina;
        this.escopo = escopo;
        this.cargo = cargo;
        this.ordem = ordem;
        this.criadaEm = Instant.now();
    }

    /** Liga a ocorrência a um item do catálogo, por decisão do responsável. */
    public void resolverCom(NivelItem nivel, Long catalogoId) {
        this.situacao = SituacaoOcorrencia.RESOLVIDA;
        this.itemCatalogoNivel = nivel;
        this.itemCatalogoId = catalogoId;
    }

    /** Desfaz a ligação com o catálogo, quando o item ligado é excluído. Volta a pendente. */
    public void desresolver() {
        this.situacao = SituacaoOcorrencia.PENDENTE;
        this.itemCatalogoNivel = null;
        this.itemCatalogoId = null;
    }

    public void ignorar() {
        this.situacao = SituacaoOcorrencia.IGNORADA;
    }

    public SituacaoOcorrencia getSituacao() {
        return situacao;
    }

    public NivelItem getItemCatalogoNivel() {
        return itemCatalogoNivel;
    }

    public Long getItemCatalogoId() {
        return itemCatalogoId;
    }

    public Long getId() {
        return id;
    }

    public Preparacao getPreparacao() {
        return preparacao;
    }

    public ExtracaoEdital getExtracao() {
        return extracao;
    }

    public OcorrenciaEdital getPai() {
        return pai;
    }

    public NivelItem getNivel() {
        return nivel;
    }

    public String getNome() {
        return nome;
    }

    public String getTextoOriginal() {
        return textoOriginal;
    }

    public Integer getPagina() {
        return pagina;
    }

    public Escopo getEscopo() {
        return escopo;
    }

    public String getCargo() {
        return cargo;
    }

    public Integer getOrdem() {
        return ordem;
    }
}
