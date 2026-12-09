package br.com.dealflow.application.port.out;

/** Áudio para texto. */
public interface Transcritor {

	String transcrever(byte[] audio, String nomeDoArquivo);

}
