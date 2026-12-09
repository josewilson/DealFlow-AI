package br.com.pedidos.api.orcamento.application;

public class ComandoVazioException extends IllegalArgumentException {

	public ComandoVazioException() {
		super("O comando está vazio: envie um texto ou um áudio com fala");
	}

}
