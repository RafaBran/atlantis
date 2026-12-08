package br.com.atlantis.backend.estudo.api;

import br.com.atlantis.backend.estudo.aplicacao.EstudoRespostas.EstudoItem;
import br.com.atlantis.backend.estudo.aplicacao.EstudoService;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Estudo de um item vinculado: anotações, materiais, marcação de estudado e rascunhos da IA. */
@RestController
@RequestMapping("/api/vinculos/{vinculoId}/estudo")
public class EstudoController {

    public record TextoRequest(String texto) {
    }

    public record EstudadoRequest(boolean estudado) {
    }

    public record MaterialRequest(String titulo, String url, String observacao) {
    }

    public record DecisaoRequest(boolean aceitar) {
    }

    private final EstudoService estudo;

    public EstudoController(EstudoService estudo) {
        this.estudo = estudo;
    }

    @GetMapping
    public EstudoItem detalhe(@PathVariable Long vinculoId) {
        return estudo.detalhe(vinculoId);
    }

    @PutMapping("/nota")
    public EstudoItem salvarNota(@PathVariable Long vinculoId, @RequestBody TextoRequest request) {
        return estudo.salvarNota(vinculoId, request == null ? null : request.texto());
    }

    @PutMapping("/estudado")
    public EstudoItem marcarEstudado(@PathVariable Long vinculoId, @RequestBody EstudadoRequest request) {
        return estudo.marcarEstudado(vinculoId, request != null && request.estudado());
    }

    @PostMapping("/materiais")
    public EstudoItem adicionarMaterial(@PathVariable Long vinculoId, @RequestBody MaterialRequest request) {
        if (request == null) {
            throw br.com.atlantis.backend.compartilhado.erro.ErroNegocio.invalido("Corpo da requisição obrigatório.");
        }
        return estudo.adicionarMaterial(vinculoId, request.titulo(), request.url(), request.observacao());
    }

    @DeleteMapping("/materiais/{materialId}")
    public EstudoItem removerMaterial(@PathVariable Long vinculoId, @PathVariable Long materialId) {
        return estudo.removerMaterial(vinculoId, materialId);
    }

    @PostMapping("/rascunhos")
    public EstudoItem gerarRascunho(@PathVariable Long vinculoId) {
        return estudo.gerarRascunho(vinculoId);
    }

    @PostMapping("/rascunhos/{rascunhoId}/decisao")
    public EstudoItem decidirRascunho(@PathVariable Long vinculoId, @PathVariable Long rascunhoId,
                                      @RequestBody DecisaoRequest request) {
        return estudo.decidirRascunho(vinculoId, rascunhoId, request != null && request.aceitar());
    }
}
