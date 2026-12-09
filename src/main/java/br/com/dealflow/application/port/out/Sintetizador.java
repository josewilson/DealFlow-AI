package br.com.dealflow.application.port.out;

/** Texto para áudio (voz). */
public interface Sintetizador {

	byte[] sintetizar(String texto);

}
