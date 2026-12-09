package br.com.dealflow.adapter.out.ai;

import org.springframework.ai.audio.tts.TextToSpeechModel;

import br.com.dealflow.application.port.out.Sintetizador;

public class OpenAiSintetizador implements Sintetizador {

	private final TextToSpeechModel modelo;

	public OpenAiSintetizador(TextToSpeechModel modelo) {
		this.modelo = modelo;
	}

	@Override
	public byte[] sintetizar(String texto) {
		return modelo.call(texto);
	}

}
