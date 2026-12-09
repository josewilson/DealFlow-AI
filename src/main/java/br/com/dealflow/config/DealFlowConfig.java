package br.com.dealflow.config;

import java.time.Clock;

import org.springframework.ai.audio.transcription.TranscriptionModel;
import org.springframework.ai.audio.tts.TextToSpeechModel;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import br.com.dealflow.adapter.out.ai.FerramentasOrcamento;
import br.com.dealflow.adapter.out.ai.SpringAiAssistente;
import br.com.dealflow.adapter.out.ai.SpringAiSintetizador;
import br.com.dealflow.adapter.out.ai.SpringAiTranscritor;
import br.com.dealflow.application.ComandoService;
import br.com.dealflow.application.OrcamentoService;
import br.com.dealflow.application.port.in.ConsultarOrcamento;
import br.com.dealflow.application.port.in.ProcessarComando;
import br.com.dealflow.application.port.in.RegistrarTransacao;
import br.com.dealflow.application.port.out.Assistente;
import br.com.dealflow.application.port.out.Sintetizador;
import br.com.dealflow.application.port.out.Transacoes;
import br.com.dealflow.application.port.out.Transcritor;

@Configuration
public class DealFlowConfig {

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
		return new SpringAiAssistente(builder, ferramentas, relogio);
	}

	@Bean
	public Transcritor transcritor(TranscriptionModel modelo) {
		return new SpringAiTranscritor(modelo);
	}

	@Bean
	@ConditionalOnProperty(name = "dealflow.voz.servidor", havingValue = "true", matchIfMissing = false)
	public Sintetizador sintetizador(TextToSpeechModel modelo) {
		return new SpringAiSintetizador(modelo);
	}

	@Bean
	public ProcessarComando processarComando(Transcritor transcritor, Assistente assistente,
			ObjectProvider<Sintetizador> sintetizador) {
		return new ComandoService(transcritor, assistente, sintetizador.getIfAvailable());
	}

}
