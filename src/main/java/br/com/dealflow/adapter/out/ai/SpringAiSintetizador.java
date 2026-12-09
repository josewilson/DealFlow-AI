package br.com.dealflow.adapter.out.ai;

import org.springframework.ai.audio.tts.TextToSpeechModel;

import br.com.dealflow.application.ProvedorDeIaException;
import br.com.dealflow.application.port.out.Sintetizador;

public class SpringAiSintetizador implements Sintetizador {

	private final TextToSpeechModel modelo;

	public SpringAiSintetizador(TextToSpeechModel modelo) {
		this.modelo = modelo;
	}

	@Override
	public byte[] sintetizar(String texto) {
		try {
			return modelo.call(texto);
		} catch (RuntimeException e) {
			throw new ProvedorDeIaException("voz", e);
		}
	}

}
