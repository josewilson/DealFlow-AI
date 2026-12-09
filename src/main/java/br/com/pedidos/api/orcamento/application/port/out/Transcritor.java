package br.com.pedidos.api.orcamento.application.port.out;

/** Áudio para texto. */
public interface Transcritor {

	String transcrever(byte[] audio, String nomeDoArquivo);

}
