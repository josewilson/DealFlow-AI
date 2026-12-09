package br.com.dealflow.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ComandoServiceTest {

	private final ComandoService comando = new ComandoService((audio, nome) -> "gastei 10 no uber",
			texto -> "Resposta para: " + texto, texto -> texto.getBytes());

	@Test
	@DisplayName("áudio -> transcrição -> IA: a transcrição vira o comando enviado ao assistente")
	void fluxoDeAudio() {
		var r = comando.porAudio(new byte[] { 1 }, "a.mp3");
		assertThat(r.transcricao()).isEqualTo("gastei 10 no uber");
		assertThat(r.resposta()).isEqualTo("Resposta para: gastei 10 no uber");
	}

	@Test
	@DisplayName("sem sintetizador (voz desligada), falar lança VozIndisponivelException")
	void semVoz() {
		var semVoz = new ComandoService((a, n) -> "x", t -> "y", null);
		assertThat(semVoz.porTexto("oi").resposta()).isEqualTo("y");
		assertThatThrownBy(() -> semVoz.falar("oi")).isInstanceOf(VozIndisponivelException.class);
	}

	@Test
	@DisplayName("recusa áudio e texto vazios sem chamar a IA; sintetiza a voz")
	void vazioEVoz() {
		assertThatThrownBy(() -> comando.porAudio(new byte[0], "a.mp3")).isInstanceOf(ComandoVazioException.class);
		assertThatThrownBy(() -> comando.porTexto("  ")).isInstanceOf(ComandoVazioException.class);
		assertThat(comando.falar("oi")).isEqualTo("oi".getBytes());
	}

}
