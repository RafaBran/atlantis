package br.com.atlantis.backend.ia.dominio;

/**
 * Porta de acesso a um modelo de IA. A aplicação conhece só esta interface; o fornecedor
 * concreto (hoje, a Anthropic) fica na infraestrutura e pode ser trocado sem mexer nas regras.
 *
 * O modelo é pedido a devolver dados por meio de uma "ferramenta" com esquema fixo. A resposta
 * é tratada como dado não confiável: quem chama deve validar antes de usar.
 */
public interface ProvedorIa {

    RespostaFerramenta chamarFerramenta(RequisicaoFerramenta requisicao);

    record RequisicaoFerramenta(String instrucaoSistema,
                                String conteudoUsuario,
                                String nomeFerramenta,
                                String descricaoFerramenta,
                                String schemaJson) {
    }

    /** {@code jsonEntrada}: os dados que o modelo devolveu, como JSON. */
    record RespostaFerramenta(String modelo, String jsonEntrada) {
    }
}
