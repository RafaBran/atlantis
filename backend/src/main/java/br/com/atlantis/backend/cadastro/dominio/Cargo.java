package br.com.atlantis.backend.cadastro.dominio;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "cargo")
public class Cargo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "concurso_id", nullable = false)
    private Concurso concurso;

    @Column(nullable = false, length = 200)
    private String nome;

    protected Cargo() {
    }

    public Cargo(Concurso concurso, String nome) {
        this.concurso = concurso;
        this.nome = nome;
    }

    /** Troca o nome. A unicidade por concurso é garantida pelo banco e tratada no serviço. */
    public void renomear(String nome) {
        this.nome = nome;
    }

    public Long getId() {
        return id;
    }

    public Concurso getConcurso() {
        return concurso;
    }

    public String getNome() {
        return nome;
    }
}
