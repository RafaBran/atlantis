package br.com.atlantis.backend.catalogo.dominio;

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

import java.time.Instant;

/**
 * Liga uma preparação a UM item do catálogo, em qualquer nível.
 * O banco garante que apenas o campo correspondente ao nível esteja preenchido.
 */
@Entity
@Table(name = "vinculo_conteudo")
public class VinculoConteudo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "preparacao_id", nullable = false)
    private Preparacao preparacao;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private NivelConteudo nivel;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "disciplina_id")
    private Disciplina disciplina;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "topico_id")
    private Topico topico;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "subtopico_id")
    private Subtopico subtopico;

    @Column(name = "criado_em", nullable = false, updatable = false)
    private Instant criadoEm;

    protected VinculoConteudo() {
    }

    private VinculoConteudo(Preparacao preparacao, NivelConteudo nivel,
                            Disciplina disciplina, Topico topico, Subtopico subtopico) {
        this.preparacao = preparacao;
        this.nivel = nivel;
        this.disciplina = disciplina;
        this.topico = topico;
        this.subtopico = subtopico;
        this.criadoEm = Instant.now();
    }

    public static VinculoConteudo deDisciplina(Preparacao p, Disciplina d) {
        return new VinculoConteudo(p, NivelConteudo.DISCIPLINA, d, null, null);
    }

    public static VinculoConteudo deTopico(Preparacao p, Topico t) {
        return new VinculoConteudo(p, NivelConteudo.TOPICO, null, t, null);
    }

    public static VinculoConteudo deSubtopico(Preparacao p, Subtopico s) {
        return new VinculoConteudo(p, NivelConteudo.SUBTOPICO, null, null, s);
    }

    public Long getId() {
        return id;
    }

    public Preparacao getPreparacao() {
        return preparacao;
    }

    public NivelConteudo getNivel() {
        return nivel;
    }

    public Disciplina getDisciplina() {
        return disciplina;
    }

    public Topico getTopico() {
        return topico;
    }

    public Subtopico getSubtopico() {
        return subtopico;
    }

    public Instant getCriadoEm() {
        return criadoEm;
    }
}
