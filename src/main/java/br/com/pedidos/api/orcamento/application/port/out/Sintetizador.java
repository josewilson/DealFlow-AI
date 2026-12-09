package br.com.pedidos.api.orcamento.application.port.out;

/** Texto para áudio (voz). */
public interface Sintetizador {

	byte[] sintetizar(String texto);

}
