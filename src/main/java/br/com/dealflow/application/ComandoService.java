package br.com.dealflow.application;

import br.com.dealflow.application.port.in.ProcessarComando;
import br.com.dealflow.application.port.out.Assistente;
import br.com.dealflow.application.port.out.Sintetizador;
import br.com.dealflow.application.port.out.Transcritor;

/** Fluxo: áudio -> texto -> IA entende e executa funções -> resposta (-> voz). */
public class ComandoService implements ProcessarComando {

	private final Transcritor transcritor;
	private final Assistente assistente;
	private final Sintetizador sintetizador;

	/** {@code sintetizador} pode ser null: sem voz no servidor, {@link #falar} lança VozIndisponivelException. */
	public ComandoService(Transcritor transcritor, Assistente assistente, Sintetizador sintetizador) {
		this.transcritor = transcritor;
		this.assistente = assistente;
		this.sintetizador = sintetizador;
	}

	@Override
	public Resultado porTexto(String comando) {
		if (comando == null || comando.isBlank()) {
			throw new ComandoVazioException();
		}
		return new Resultado(comando.strip(), assistente.responder(comando.strip()));
	}

	@Override
	public Resultado porAudio(byte[] audio, String nomeDoArquivo) {
		if (audio == null || audio.length == 0) {
			throw new ComandoVazioException();
		}
		return porTexto(transcritor.transcrever(audio, nomeDoArquivo));
	}

	@Override
	public byte[] falar(String texto) {
		if (sintetizador == null) {
			throw new VozIndisponivelException();
		}
		return sintetizador.sintetizar(texto);
	}

}
