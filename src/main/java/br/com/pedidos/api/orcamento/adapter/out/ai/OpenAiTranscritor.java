package br.com.pedidos.api.orcamento.adapter.out.ai;

import org.springframework.ai.audio.transcription.TranscriptionModel;
import org.springframework.core.io.ByteArrayResource;

import br.com.pedidos.api.orcamento.application.port.out.Transcritor;

public class OpenAiTranscritor implements Transcritor {

	private final TranscriptionModel modelo;

	public OpenAiTranscritor(TranscriptionModel modelo) {
		this.modelo = modelo;
	}

	@Override
	public String transcrever(byte[] audio, String nomeDoArquivo) {
		// A OpenAI deduz o formato pela extensão, então o nome precisa ser repassado.
		String nome = nomeDoArquivo == null || nomeDoArquivo.isBlank() ? "comando.mp3" : nomeDoArquivo;
		return modelo.transcribe(new ByteArrayResource(audio) {
			@Override
			public String getFilename() {
				return nome;
			}
		});
	}

}
