package br.com.dealflow.domain;

public class TransacaoInvalidaException extends IllegalArgumentException {

	public TransacaoInvalidaException(String mensagem) {
		super(mensagem);
	}

}
