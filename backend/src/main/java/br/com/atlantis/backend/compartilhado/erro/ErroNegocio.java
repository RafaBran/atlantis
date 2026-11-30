package br.com.atlantis.backend.compartilhado.erro;

/**
 * Erro de regra de negócio ou de serviço externo. Não conhece HTTP: quem converte a categoria
 * em status é o {@link TratadorErros}, na camada de entrada.
 */
public class ErroNegocio extends RuntimeException {

    public enum Categoria {
        INVALIDO,
        NAO_ENCONTRADO,
        CONFLITO,
        /** Serviço externo respondeu, mas com resposta inválida ou recusa. */
        SERVICO_EXTERNO,
        /** Serviço externo indisponível ou não configurado. */
        SERVICO_INDISPONIVEL
    }

    private final Categoria categoria;

    private ErroNegocio(Categoria categoria, String mensagem) {
        super(mensagem);
        this.categoria = categoria;
    }

    public static ErroNegocio invalido(String mensagem) {
        return new ErroNegocio(Categoria.INVALIDO, mensagem);
    }

    public static ErroNegocio naoEncontrado(String mensagem) {
        return new ErroNegocio(Categoria.NAO_ENCONTRADO, mensagem);
    }

    public static ErroNegocio conflito(String mensagem) {
        return new ErroNegocio(Categoria.CONFLITO, mensagem);
    }

    public static ErroNegocio servicoExterno(String mensagem) {
        return new ErroNegocio(Categoria.SERVICO_EXTERNO, mensagem);
    }

    public static ErroNegocio servicoIndisponivel(String mensagem) {
        return new ErroNegocio(Categoria.SERVICO_INDISPONIVEL, mensagem);
    }

    public Categoria getCategoria() {
        return categoria;
    }
}
