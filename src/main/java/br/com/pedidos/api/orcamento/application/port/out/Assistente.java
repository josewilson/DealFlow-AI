package br.com.pedidos.api.orcamento.application.port.out;

/** IA que entende o comando, executa as funções do orçamento (tool calling) e devolve a resposta em texto. */
public interface Assistente {

	String responder(String comando);

}
