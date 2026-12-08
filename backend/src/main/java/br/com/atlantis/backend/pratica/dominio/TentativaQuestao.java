package br.com.atlantis.backend.pratica.dominio;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.Instant;

/** Registro de uma resposta do responsável a uma questão. */
@Entity
@Table(name = "tentativa_questao")
public class TentativaQuestao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "questao_id", nullable = false)
    private Questao questao;

    @Column(name = "letra_escolhida", nullable = false, length = 1)
    private String letraEscolhida;

    @Column(nullable = false)
    private boolean acertou;

    @Column(name = "respondido_em", nullable = false, updatable = false)
    private Instant respondidoEm;

    protected TentativaQuestao() {
    }

    public TentativaQuestao(Questao questao, String letraEscolhida, boolean acertou) {
        this.questao = questao;
        this.letraEscolhida = letraEscolhida;
        this.acertou = acertou;
        this.respondidoEm = Instant.now();
    }

    public boolean isAcertou() {
        return acertou;
    }

    public String getLetraEscolhida() {
        return letraEscolhida;
    }
}
