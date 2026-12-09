package br.com.pedidos.api.config;

import java.time.Clock;

import org.springframework.ai.audio.transcription.TranscriptionModel;
import org.springframework.ai.audio.tts.TextToSpeechModel;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import br.com.pedidos.api.orcamento.adapter.out.ai.FerramentasOrcamento;
import br.com.pedidos.api.orcamento.adapter.out.ai.OpenAiAssistente;
import br.com.pedidos.api.orcamento.adapter.out.ai.OpenAiSintetizador;
import br.com.pedidos.api.orcamento.adapter.out.ai.OpenAiTranscritor;
import br.com.pedidos.api.orcamento.application.ComandoService;
import br.com.pedidos.api.orcamento.application.OrcamentoService;
import br.com.pedidos.api.orcamento.application.port.in.ConsultarOrcamento;
import br.com.pedidos.api.orcamento.application.port.in.ProcessarComando;
import br.com.pedidos.api.orcamento.application.port.in.RegistrarTransacao;
import br.com.pedidos.api.orcamento.application.port.out.Assistente;
import br.com.pedidos.api.orcamento.application.port.out.Sintetizador;
import br.com.pedidos.api.orcamento.application.port.out.Transacoes;
import br.com.pedidos.api.orcamento.application.port.out.Transcritor;

@Configuration
public class OrcamentoConfig {

	@Bean
	public Clock relogio() {
		return Clock.systemDefaultZone();
	}

	@Bean
	public OrcamentoService orcamentoService(Transacoes transacoes, Clock relogio) {
		return new OrcamentoService(transacoes, relogio);
	}

	@Bean
	public FerramentasOrcamento ferramentasOrcamento(RegistrarTransacao registrar, ConsultarOrcamento consultar) {
		return new FerramentasOrcamento(registrar, consultar);
	}

	@Bean
	public Assistente assistente(ChatClient.Builder builder, FerramentasOrcamento ferramentas, Clock relogio) {
		return new OpenAiAssistente(builder, ferramentas, relogio);
	}

	@Bean
	public Transcritor transcritor(TranscriptionModel modelo) {
		return new OpenAiTranscritor(modelo);
	}

	@Bean
	public Sintetizador sintetizador(TextToSpeechModel modelo) {
		return new OpenAiSintetizador(modelo);
	}

	@Bean
	public ProcessarComando processarComando(Transcritor transcritor, Assistente assistente,
			Sintetizador sintetizador) {
		return new ComandoService(transcritor, assistente, sintetizador);
	}

}
