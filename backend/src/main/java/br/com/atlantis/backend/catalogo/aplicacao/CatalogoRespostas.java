package br.com.atlantis.backend.catalogo.aplicacao;

import br.com.atlantis.backend.catalogo.dominio.NivelConteudo;

import java.time.Instant;
import java.util.List;

/** Respostas produzidas pela aplicação do catálogo. */
public final class CatalogoRespostas {

    private CatalogoRespostas() {
    }

    public record ItemResposta(Long id, String nome) {
    }

    public record TopicoArvore(Long id, String nome, String descricao, List<ItemResposta> subtopicos) {
    }

    public record DisciplinaArvore(Long id, String nome, List<TopicoArvore> topicos) {
    }

    public record VinculoResposta(Long id, NivelConteudo nivel, Long itemId,
                                  String nome, String caminho, Instant criadoEm) {
    }
}
