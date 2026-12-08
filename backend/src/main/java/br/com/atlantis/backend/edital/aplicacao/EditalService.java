package br.com.atlantis.backend.edital.aplicacao;

import br.com.atlantis.backend.cadastro.dominio.Preparacao;
import br.com.atlantis.backend.cadastro.infraestrutura.PreparacaoRepository;
import br.com.atlantis.backend.compartilhado.erro.ErroNegocio;
import br.com.atlantis.backend.edital.dominio.EditalResumo;
import br.com.atlantis.backend.edital.dominio.EditalVersao;
import br.com.atlantis.backend.edital.infraestrutura.EditalVersaoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;

/**
 * Envio e consulta de editais em PDF.
 *
 * Regras: arquivo não vazio, até 50 MB, com cabeçalho de PDF (verificado pelo conteúdo, não
 * pela extensão). Cada envio cria a próxima versão. Não é aceito reenviar a versão atual
 * sem alteração (mesmo SHA-256). Versões anteriores não são alteradas.
 */
@Service
public class EditalService {

    static final long TAMANHO_MAXIMO_BYTES = 50L * 1024 * 1024;
    private static final byte[] CABECALHO_PDF = "%PDF-".getBytes(StandardCharsets.US_ASCII);
    private static final int TAMANHO_MAXIMO_NOME = 255;

    private final PreparacaoRepository preparacoes;
    private final EditalVersaoRepository editais;

    public EditalService(PreparacaoRepository preparacoes, EditalVersaoRepository editais) {
        this.preparacoes = preparacoes;
        this.editais = editais;
    }

    @Transactional
    public EditalResumo enviar(Long preparacaoId, String nomeArquivo, byte[] conteudo) {
        validarPdf(conteudo);
        Preparacao preparacao = buscarPreparacao(preparacaoId);
        String sha = sha256(conteudo);

        var ultima = editais.findTopByPreparacaoIdOrderByNumeroDesc(preparacaoId);
        if (ultima.isPresent() && ultima.get().getSha256().equals(sha)) {
            throw ErroNegocio.conflito("Este arquivo já é a versão atual do edital desta preparação.");
        }
        int proximoNumero = ultima.map(e -> e.getNumero() + 1).orElse(1);

        EditalVersao salva = editais.save(new EditalVersao(
                preparacao, proximoNumero, normalizarNome(nomeArquivo), conteudo, sha));
        return new EditalResumo(salva.getId(), salva.getNumero(), salva.getNomeArquivo(),
                salva.getTamanhoBytes(), salva.getSha256(), salva.getEnviadoEm());
    }

    @Transactional(readOnly = true)
    public List<EditalResumo> listar(Long preparacaoId) {
        buscarPreparacao(preparacaoId);
        return editais.listarResumos(preparacaoId);
    }

    @Transactional(readOnly = true)
    public EditalVersao versao(Long preparacaoId, int numero) {
        buscarPreparacao(preparacaoId);
        return editais.findByPreparacaoIdAndNumero(preparacaoId, numero)
                .orElseThrow(() -> ErroNegocio.naoEncontrado("Versão do edital não encontrada."));
    }

    /**
     * Apaga uma versão do edital. Não é permitido apagar versão com estrutura aprovada: ela
     * alimenta as ocorrências, a comparação e o estudo. Extrações ainda não aprovadas são apagadas junto.
     */
    @Transactional
    public void apagarVersao(Long preparacaoId, int numero) {
        EditalVersao versao = versao(preparacaoId, numero);
        if (editais.contarExtracoesAprovadas(versao.getId()).longValue() > 0) {
            throw ErroNegocio.conflito("Esta versão tem estrutura aprovada, que alimenta o conteúdo "
                    + "da preparação. Ela não pode ser apagada.");
        }
        editais.delete(versao);
    }

    // ---------------------------------------------------------------- auxiliares

    private Preparacao buscarPreparacao(Long id) {
        return preparacoes.findById(id)
                .orElseThrow(() -> ErroNegocio.naoEncontrado("Preparação não encontrada."));
    }

    static void validarPdf(byte[] conteudo) {
        if (conteudo == null || conteudo.length == 0) {
            throw ErroNegocio.invalido("O arquivo está vazio.");
        }
        if (conteudo.length > TAMANHO_MAXIMO_BYTES) {
            throw ErroNegocio.invalido("O arquivo excede o limite de 50 MB.");
        }
        if (!comecaComPdf(conteudo)) {
            throw ErroNegocio.invalido("O arquivo enviado não é um PDF válido.");
        }
    }

    static boolean comecaComPdf(byte[] conteudo) {
        if (conteudo.length < CABECALHO_PDF.length) {
            return false;
        }
        for (int i = 0; i < CABECALHO_PDF.length; i++) {
            if (conteudo[i] != CABECALHO_PDF[i]) {
                return false;
            }
        }
        return true;
    }

    /** Mantém só o nome do arquivo (sem caminho) e limita o tamanho. */
    static String normalizarNome(String nome) {
        String base = nome == null ? "edital.pdf" : nome.replace('\\', '/');
        base = base.substring(base.lastIndexOf('/') + 1).trim();
        if (base.isEmpty()) {
            base = "edital.pdf";
        }
        return base.length() > TAMANHO_MAXIMO_NOME ? base.substring(base.length() - TAMANHO_MAXIMO_NOME) : base;
    }

    static String sha256(byte[] conteudo) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(conteudo));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 indisponível na JVM", e);
        }
    }
}
