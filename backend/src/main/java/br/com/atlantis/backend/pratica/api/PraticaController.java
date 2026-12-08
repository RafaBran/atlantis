package br.com.atlantis.backend.pratica.api;

import br.com.atlantis.backend.compartilhado.erro.ErroNegocio;
import br.com.atlantis.backend.pratica.aplicacao.PraticaRespostas.AlternativaResposta;
import br.com.atlantis.backend.pratica.aplicacao.PraticaRespostas.PraticaItem;
import br.com.atlantis.backend.pratica.aplicacao.PraticaRespostas.ResultadoTentativa;
import br.com.atlantis.backend.pratica.aplicacao.PraticaService;
import br.com.atlantis.backend.pratica.dominio.TipoQuestao;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Prática de estudo de um item vinculado: flashcards e questões. */
@RestController
@RequestMapping("/api/vinculos/{vinculoId}/pratica")
public class PraticaController {

    public record FlashcardRequest(String frente, String verso) {
    }

    public record QuestaoRequest(String enunciado, TipoQuestao tipo, List<AlternativaResposta> alternativas) {
    }

    public record DecisaoRequest(boolean aceitar) {
    }

    public record TentativaRequest(String letra) {
    }

    private final PraticaService pratica;

    public PraticaController(PraticaService pratica) {
        this.pratica = pratica;
    }

    @GetMapping
    public PraticaItem detalhe(@PathVariable Long vinculoId) {
        return pratica.detalhe(vinculoId);
    }

    @PostMapping("/flashcards")
    public PraticaItem criarFlashcard(@PathVariable Long vinculoId, @RequestBody FlashcardRequest request) {
        if (request == null) throw ErroNegocio.invalido("Corpo da requisição obrigatório.");
        return pratica.criarFlashcard(vinculoId, request.frente(), request.verso());
    }

    @PostMapping("/flashcards/gerar")
    public PraticaItem gerarFlashcards(@PathVariable Long vinculoId) {
        return pratica.gerarFlashcards(vinculoId);
    }

    @PostMapping("/flashcards/{flashcardId}/decisao")
    public PraticaItem decidirFlashcard(@PathVariable Long vinculoId, @PathVariable Long flashcardId,
                                        @RequestBody DecisaoRequest request) {
        return pratica.decidirFlashcard(vinculoId, flashcardId, request != null && request.aceitar());
    }

    @PostMapping("/questoes")
    public PraticaItem criarQuestao(@PathVariable Long vinculoId, @RequestBody QuestaoRequest request) {
        if (request == null) throw ErroNegocio.invalido("Corpo da requisição obrigatório.");
        return pratica.criarQuestao(vinculoId, request.enunciado(), request.tipo(), request.alternativas());
    }

    @PostMapping("/questoes/gerar")
    public PraticaItem gerarQuestoes(@PathVariable Long vinculoId) {
        return pratica.gerarQuestoes(vinculoId);
    }

    @PostMapping("/questoes/{questaoId}/decisao")
    public PraticaItem decidirQuestao(@PathVariable Long vinculoId, @PathVariable Long questaoId,
                                      @RequestBody DecisaoRequest request) {
        return pratica.decidirQuestao(vinculoId, questaoId, request != null && request.aceitar());
    }

    @PostMapping("/questoes/{questaoId}/tentativas")
    public ResultadoTentativa responder(@PathVariable Long vinculoId, @PathVariable Long questaoId,
                                        @RequestBody TentativaRequest request) {
        return pratica.responder(vinculoId, questaoId, request == null ? null : request.letra());
    }
}
