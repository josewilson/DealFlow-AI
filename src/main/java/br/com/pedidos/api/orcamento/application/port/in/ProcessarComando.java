package br.com.pedidos.api.orcamento.application.port.in;

public interface ProcessarComando {

	Resultado porTexto(String comando);

	Resultado porAudio(byte[] audio, String nomeDoArquivo);

	/** Gera a voz de uma resposta. */
	byte[] falar(String texto);

	record Resultado(String transcricao, String resposta) {
	}

}
