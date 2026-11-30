package br.com.atlantis.backend.catalogo.api;

import br.com.atlantis.backend.catalogo.api.CatalogoDtos.NomeRequest;
import br.com.atlantis.backend.catalogo.api.CatalogoDtos.TopicoRequest;
import br.com.atlantis.backend.catalogo.aplicacao.CatalogoConsultaService;
import br.com.atlantis.backend.catalogo.aplicacao.CatalogoRespostas.DisciplinaArvore;
import br.com.atlantis.backend.catalogo.aplicacao.CatalogoRespostas.ItemResposta;
import br.com.atlantis.backend.catalogo.aplicacao.CatalogoRespostas.TopicoArvore;
import br.com.atlantis.backend.catalogo.aplicacao.CatalogoService;
import br.com.atlantis.backend.compartilhado.erro.ErroNegocio;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/catalogo")
public class CatalogoController {

    private final CatalogoService catalogo;
    private final CatalogoConsultaService consultas;

    public CatalogoController(CatalogoService catalogo, CatalogoConsultaService consultas) {
        this.catalogo = catalogo;
        this.consultas = consultas;
    }

    @GetMapping
    public List<DisciplinaArvore> arvore() {
        return consultas.listarArvore();
    }

    @PostMapping("/disciplinas")
    public ResponseEntity<DisciplinaArvore> criarDisciplina(@RequestBody NomeRequest request) {
        var d = catalogo.criarDisciplina(request == null ? null : request.nome());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new DisciplinaArvore(d.getId(), d.getNome(), List.of()));
    }

    @PostMapping("/disciplinas/{disciplinaId}/topicos")
    public ResponseEntity<TopicoArvore> criarTopico(@PathVariable Long disciplinaId,
                                                    @RequestBody TopicoRequest request) {
        if (request == null) {
            throw ErroNegocio.invalido("Corpo da requisição obrigatório.");
        }
        var t = catalogo.criarTopico(disciplinaId, request.nome(), request.descricao());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new TopicoArvore(t.getId(), t.getNome(), t.getDescricao(), List.of()));
    }

    @PostMapping("/topicos/{topicoId}/subtopicos")
    public ResponseEntity<ItemResposta> criarSubtopico(@PathVariable Long topicoId,
                                                       @RequestBody NomeRequest request) {
        var s = catalogo.criarSubtopico(topicoId, request == null ? null : request.nome());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new ItemResposta(s.getId(), s.getNome()));
    }
}
