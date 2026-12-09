package br.com.dealflow.adapter.out.ai;

import java.time.Clock;
import java.time.LocalDate;

import org.springframework.ai.chat.client.ChatClient;

import br.com.dealflow.application.ProvedorDeIaException;
import br.com.dealflow.application.port.out.Assistente;

public class SpringAiAssistente implements Assistente {

	private static final String SISTEMA = """
			Você é um assistente de orçamento pessoal que responde em português do Brasil, de forma curta e natural,
			pois a resposta pode ser lida em voz alta. Para registrar ou consultar dinheiro, use SEMPRE as ferramentas;
			nunca invente valores nem diga que registrou sem chamar a ferramenta. Se a ferramenta devolver ERRO,
			explique o problema e peça o dado que falta. Se faltar o valor ou o tipo, pergunte. Hoje é %s.
			Resolva datas relativas (ontem, mês passado) para AAAA-MM-DD antes de chamar as ferramentas.
			""";

	private final ChatClient chat;
	private final Clock relogio;

	public SpringAiAssistente(ChatClient.Builder builder, FerramentasOrcamento ferramentas, Clock relogio) {
		this.chat = builder.defaultTools(ferramentas).build();
		this.relogio = relogio;
	}

	@Override
	public String responder(String comando) {
		try {
			return chat.prompt().system(SISTEMA.formatted(LocalDate.now(relogio))).user(comando).call().content();
		} catch (RuntimeException e) {
			throw new ProvedorDeIaException("entendimento do comando", e);
		}
	}

}
