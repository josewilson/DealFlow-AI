package br.com.pedidos.api.orcamento.domain;

public class TransacaoInvalidaException extends IllegalArgumentException {

	public TransacaoInvalidaException(String mensagem) {
		super(mensagem);
	}

}
