package br.com.atlantis.backend.revisao.api;

import br.com.atlantis.backend.catalogo.dominio.DificuldadeRevisao;
import br.com.atlantis.backend.revisao.aplicacao.RevisaoRespostas.ItemRevisao;
import br.com.atlantis.backend.revisao.aplicacao.RevisaoRespostas.ResultadoRevisao;
import br.com.atlantis.backend.revisao.aplicacao.RevisaoService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

/** Revisões espaçadas dos itens estudados. */
@RestController
@RequestMapping("/api")
public class RevisaoController {

    public record RevisaoRequest(DificuldadeRevisao dificuldade) {
    }

    private final RevisaoService revisoes;

    public RevisaoController(RevisaoService revisoes) {
        this.revisoes = revisoes;
    }

    /** Revisões devidas até a data (padrão: hoje). Inclui as atrasadas. */
    @GetMapping("/revisoes")
    public List<ItemRevisao> devidas(@RequestParam(required = false)
                                     @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate data) {
        return revisoes.devidasAte(data == null ? LocalDate.now() : data);
    }

    @PostMapping("/vinculos/{vinculoId}/revisoes")
    public ResultadoRevisao registrar(@PathVariable Long vinculoId, @RequestBody RevisaoRequest request) {
        return revisoes.registrar(vinculoId, request == null ? null : request.dificuldade());
    }
}
