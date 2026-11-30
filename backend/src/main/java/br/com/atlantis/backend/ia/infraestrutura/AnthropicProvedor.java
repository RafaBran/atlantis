package br.com.atlantis.backend.ia.infraestrutura;

import br.com.atlantis.backend.compartilhado.erro.ErroNegocio;
import br.com.atlantis.backend.ia.dominio.ProvedorIa;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

/**
 * Adaptador para a API de Mensagens da Anthropic. A chave vem da variável de ambiente
 * ANTHROPIC_API_KEY (nunca do repositório).
 */
@Component
public class AnthropicProvedor implements ProvedorIa {

    private static final URI ENDPOINT = URI.create("https://api.anthropic.com/v1/messages");
    private static final String VERSAO_API = "2023-06-01";
    private static final long MAX_TOKENS_SAIDA = 16_000L;

    private final String apiKey;
    private final String modelo;
    private final Duration timeout;
    private final ObjectMapper mapper;
    private final HttpClient http;

    public AnthropicProvedor(@Value("${anthropic.api-key:}") String apiKey,
                             @Value("${anthropic.modelo}") String modelo,
                             @Value("${anthropic.timeout-segundos:300}") long timeoutSegundos,
                             ObjectMapper mapper) {
        this.apiKey = apiKey;
        this.modelo = modelo;
        this.timeout = Duration.ofSeconds(timeoutSegundos);
        this.mapper = mapper;
        this.http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(20)).build();
    }

    @Override
    public RespostaFerramenta chamarFerramenta(RequisicaoFerramenta requisicao) {
        if (apiKey == null || apiKey.isBlank()) {
            throw ErroNegocio.servicoIndisponivel(
                    "A IA não está configurada: defina a variável ANTHROPIC_API_KEY e reinicie o backend.");
        }
        JsonNode corpoResposta = enviar(montarCorpo(requisicao));
        JsonNode entrada = extrairEntradaDaFerramenta(corpoResposta, requisicao.nomeFerramenta());
        return new RespostaFerramenta(modelo, mapper.writeValueAsString(entrada));
    }

    private ObjectNode montarCorpo(RequisicaoFerramenta r) {
        ObjectNode corpo = mapper.createObjectNode();
        corpo.put("model", modelo);
        corpo.put("max_tokens", MAX_TOKENS_SAIDA);
        corpo.put("system", r.instrucaoSistema());

        ArrayNode ferramentas = corpo.putArray("tools");
        ObjectNode ferramenta = ferramentas.addObject();
        ferramenta.put("name", r.nomeFerramenta());
        ferramenta.put("description", r.descricaoFerramenta());
        ferramenta.set("input_schema", mapper.readTree(r.schemaJson()));

        ObjectNode escolha = corpo.putObject("tool_choice");
        escolha.put("type", "auto");

        ArrayNode mensagens = corpo.putArray("messages");
        ObjectNode usuario = mensagens.addObject();
        usuario.put("role", "user");
        usuario.put("content", r.conteudoUsuario());
        return corpo;
    }

    private JsonNode enviar(ObjectNode corpo) {
        try {
            HttpRequest pedido = HttpRequest.newBuilder(ENDPOINT)
                    .timeout(timeout)
                    .header("x-api-key", apiKey)
                    .header("anthropic-version", VERSAO_API)
                    .header("content-type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(corpo)))
                    .build();
            HttpResponse<String> resposta = http.send(pedido, HttpResponse.BodyHandlers.ofString());
            if (resposta.statusCode() != 200) {
                throw ErroNegocio.servicoExterno(
                        "A IA recusou o pedido (HTTP " + resposta.statusCode()
                                + "). Verifique a chave e o limite de uso.");
            }
            return mapper.readTree(resposta.body());
        } catch (IOException e) {
            throw ErroNegocio.servicoIndisponivel("Não foi possível falar com a IA agora. Tente novamente.");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw ErroNegocio.servicoIndisponivel("A chamada à IA foi interrompida.");
        }
    }

    private JsonNode extrairEntradaDaFerramenta(JsonNode corpo, String nomeFerramenta) {
        for (JsonNode bloco : corpo.path("content")) {
            if ("tool_use".equals(bloco.path("type").asString())
                    && nomeFerramenta.equals(bloco.path("name").asString())) {
                return bloco.path("input");
            }
        }
        throw ErroNegocio.servicoExterno("A IA não devolveu a estrutura no formato esperado.");
    }
}
