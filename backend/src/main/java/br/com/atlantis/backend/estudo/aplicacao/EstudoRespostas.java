package br.com.atlantis.backend.estudo.aplicacao;

import br.com.atlantis.backend.estudo.dominio.SituacaoRascunho;
import br.com.atlantis.backend.extracao.dominio.NivelItem;

import java.time.Instant;
import java.util.List;

/** Respostas do estudo de um item vinculado à preparação. */
public final class EstudoRespostas {

    private EstudoRespostas() {
    }

    public record MaterialResposta(Long id, String titulo, String url, String observacao) {
    }

    public record RascunhoResposta(Long id, String texto, String modelo, SituacaoRascunho situacao,
                                   Instant geradoEm, Instant decididoEm) {
    }

    /** Estudo de um item: texto de referência do edital, anotações, materiais e rascunhos da IA. */
    public record EstudoItem(Long vinculoId, NivelItem nivel, String nome, String caminho,
                             String textoOriginal, Integer paginaOriginal, Instant estudadoEm,
                             String nota, List<MaterialResposta> materiais,
                             List<RascunhoResposta> rascunhos) {
    }
}
