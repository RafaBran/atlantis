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
import java.time.LocalDate;

/**
 * Liga uma preparação a UM item do catálogo, em qualquer nível.
 * O banco garante que apenas o campo correspondente ao nível esteja preenchido.
 */
@Entity
@Table(name = "vinculo_conteudo")
public class VinculoConteudo {

    /** Intervalos das revisões, em dias, contados a partir do estudo ou da revisão anterior. */
    public static final int[] INTERVALOS_DIAS = {1, 7, 15, 30};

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

    @Column(name = "estudado_em")
    private Instant estudadoEm;

    /** Índice do próximo intervalo em INTERVALOS_DIAS. */
    @Column(name = "etapa_revisao", nullable = false)
    private int etapaRevisao;

    @Column(name = "proxima_revisao")
    private LocalDate proximaRevisao;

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

    /**
     * Marca como estudado ou desmarca. Ao estudar pela primeira vez, a primeira revisão
     * fica para o dia seguinte. Desmarcar apaga a agenda.
     */
    public void marcarEstudado(boolean estudado, LocalDate hoje) {
        boolean eraEstudado = this.estudadoEm != null;
        if (!estudado) {
            this.estudadoEm = null;
            this.etapaRevisao = 0;
            this.proximaRevisao = null;
        } else if (!eraEstudado) {
            this.estudadoEm = Instant.now();
            this.etapaRevisao = 0;
            this.proximaRevisao = hoje.plusDays(INTERVALOS_DIAS[0]);
        }
    }

    /**
     * Registra uma revisão feita hoje. FACIL pula duas etapas, MEDIO avança uma e DIFICIL
     * volta uma, para revisar com mais frequência. O intervalo máximo é 30 dias.
     */
    public void registrarRevisao(DificuldadeRevisao dificuldade, LocalDate hoje) {
        int ultima = INTERVALOS_DIAS.length - 1;
        this.etapaRevisao = switch (dificuldade) {
            case FACIL -> Math.min(etapaRevisao + 2, ultima);
            case MEDIO -> Math.min(etapaRevisao + 1, ultima);
            case DIFICIL -> Math.max(etapaRevisao - 1, 0);
        };
        this.proximaRevisao = hoje.plusDays(INTERVALOS_DIAS[etapaRevisao]);
    }

    /** Traz a próxima revisão para uma data anterior, nunca a adia. Usado quando você erra questões. */
    public void anteciparRevisao(LocalDate data) {
        if (this.proximaRevisao != null && this.proximaRevisao.isAfter(data)) {
            this.proximaRevisao = data;
        }
    }

    public String nome() {
        if (disciplina != null) return disciplina.getNome();
        if (topico != null) return topico.getNome();
        return subtopico.getNome();
    }

    public String caminho() {
        if (disciplina != null) return disciplina.getNome();
        if (topico != null) return topico.getDisciplina().getNome() + " › " + topico.getNome();
        return subtopico.getTopico().getDisciplina().getNome() + " › "
                + subtopico.getTopico().getNome() + " › " + subtopico.getNome();
    }

    public Instant getEstudadoEm() {
        return estudadoEm;
    }

    public LocalDate getProximaRevisao() {
        return proximaRevisao;
    }

    public int getEtapaRevisao() {
        return etapaRevisao;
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
