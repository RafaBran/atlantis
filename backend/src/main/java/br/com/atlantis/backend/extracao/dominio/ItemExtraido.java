package br.com.atlantis.backend.extracao.dominio;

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

/** Um item da estrutura proposta: disciplina, tópico ou subtópico, com o texto original do edital. */
@Entity
@Table(name = "item_extraido")
public class ItemExtraido {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "extracao_id", nullable = false)
    private ExtracaoEdital extracao;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "pai_id")
    private ItemExtraido pai;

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

    protected ItemExtraido() {
    }

    public ItemExtraido(ExtracaoEdital extracao, ItemExtraido pai, NivelItem nivel, String nome,
                        String textoOriginal, Integer pagina, Escopo escopo, String cargo, int ordem) {
        this.extracao = extracao;
        this.pai = pai;
        this.nivel = nivel;
        this.nome = nome;
        this.textoOriginal = textoOriginal;
        this.pagina = pagina;
        this.escopo = escopo;
        this.cargo = cargo;
        this.ordem = ordem;
    }

    public void renomear(String novoNome) {
        this.nome = novoNome;
    }

    /** Passa o item para outro pai, na posição dada. Usado ao mesclar um item com o anterior. */
    public void mudarPai(ItemExtraido novoPai, int novaOrdem) {
        this.pai = novoPai;
        this.ordem = novaOrdem;
    }

    /** Acrescenta texto original ao final, separado por quebra de linha. */
    public void acrescentarTexto(String texto) {
        if (texto == null || texto.isBlank()) {
            return;
        }
        this.textoOriginal = (textoOriginal == null || textoOriginal.isBlank())
                ? texto
                : textoOriginal + "\n" + texto;
    }

    public Long getId() {
        return id;
    }

    public ExtracaoEdital getExtracao() {
        return extracao;
    }

    public ItemExtraido getPai() {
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
