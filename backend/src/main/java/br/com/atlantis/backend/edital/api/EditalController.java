package br.com.atlantis.backend.edital.api;

import br.com.atlantis.backend.compartilhado.erro.ErroNegocio;
import br.com.atlantis.backend.edital.aplicacao.EditalService;
import br.com.atlantis.backend.edital.dominio.EditalResumo;
import br.com.atlantis.backend.edital.dominio.EditalVersao;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

/** Editais (PDF) de uma preparação: envio, listagem e download de cada versão. */
@RestController
@RequestMapping("/api/preparacoes/{preparacaoId}/editais")
public class EditalController {

    private final EditalService editais;

    public EditalController(EditalService editais) {
        this.editais = editais;
    }

    @GetMapping
    public List<EditalResumo> listar(@PathVariable Long preparacaoId) {
        return editais.listar(preparacaoId);
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<EditalResumo> enviar(@PathVariable Long preparacaoId,
                                               @RequestParam("arquivo") MultipartFile arquivo) {
        byte[] conteudo;
        try {
            conteudo = arquivo.getBytes();
        } catch (IOException e) {
            throw ErroNegocio.invalido("Não foi possível ler o arquivo enviado.");
        }
        EditalResumo criado = editais.enviar(preparacaoId, arquivo.getOriginalFilename(), conteudo);
        return ResponseEntity.status(HttpStatus.CREATED).body(criado);
    }

    @DeleteMapping("/{numero}")
    public ResponseEntity<Void> apagar(@PathVariable Long preparacaoId, @PathVariable int numero) {
        editais.apagarVersao(preparacaoId, numero);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{numero}/arquivo")
    public ResponseEntity<byte[]> baixar(@PathVariable Long preparacaoId, @PathVariable int numero) {
        EditalVersao versao = editais.versao(preparacaoId, numero);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename(versao.getNomeArquivo()).build().toString())
                .body(versao.getConteudo());
    }
}
