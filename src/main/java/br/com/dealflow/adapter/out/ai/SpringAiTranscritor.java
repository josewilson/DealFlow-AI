package br.com.dealflow.adapter.out.ai;

import org.springframework.ai.audio.transcription.TranscriptionModel;
import org.springframework.core.io.ByteArrayResource;

import br.com.dealflow.application.ProvedorDeIaException;
import br.com.dealflow.application.port.out.Transcritor;

public class SpringAiTranscritor implements Transcritor {

	private final TranscriptionModel modelo;

	public SpringAiTranscritor(TranscriptionModel modelo) {
		this.modelo = modelo;
	}

	@Override
	public String transcrever(byte[] audio, String nomeDoArquivo) {
		// O provedor deduz o formato pela extensão, então o nome precisa ser repassado.
		String nome = nomeDoArquivo == null || nomeDoArquivo.isBlank() ? "comando.mp3" : nomeDoArquivo;
		try {
			return modelo.transcribe(new ByteArrayResource(audio) {
				@Override
				public String getFilename() {
					return nome;
				}
			});
		} catch (RuntimeException e) {
			throw new ProvedorDeIaException("transcrição", e);
		}
	}

}
