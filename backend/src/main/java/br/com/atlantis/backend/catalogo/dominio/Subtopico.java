package br.com.atlantis.backend.catalogo.dominio;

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
@Table(name = "subtopico")
public class Subtopico {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "topico_id", nullable = false)
    private Topico topico;

    @Column(nullable = false, length = 200)
    private String nome;

    protected Subtopico() {
    }

    public Subtopico(Topico topico, String nome) {
        this.topico = topico;
        this.nome = nome;
    }

    public void renomear(String nome) {
        this.nome = nome;
    }

    public Long getId() {
        return id;
    }

    public Topico getTopico() {
        return topico;
    }

    public String getNome() {
        return nome;
    }
}
