package br.com.dealflow.adapter;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Clock;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import br.com.dealflow.adapter.in.web.OrcamentoController;
import br.com.dealflow.adapter.in.web.OrcamentoExceptionHandler;
import br.com.dealflow.application.ComandoService;
import br.com.dealflow.application.OrcamentoService;
import br.com.dealflow.application.ProvedorDeIaException;
import br.com.dealflow.application.port.out.Transacoes;
import br.com.dealflow.domain.Transacao;

/** Contrato HTTP sem contexto Spring, sem banco e sem provedor de IA (IA substituída por fakes). */
class OrcamentoControllerTest {

	private final List<Transacao> guardadas = new ArrayList<>();
	private final OrcamentoService servico = new OrcamentoService(new Transacoes() {
		public Transacao salvar(Transacao t) {
			guardadas.add(t);
			return t;
		}

		public List<Transacao> todas() {
			return guardadas;
		}
	}, Clock.systemDefaultZone());
	private final MockMvc mvc = MockMvcBuilders
			.standaloneSetup(new OrcamentoController(servico, servico,
					new ComandoService((audio, nome) -> "quanto gastei", t -> "Você gastou pouco", t -> new byte[] { 7 })))
			.setControllerAdvice(new OrcamentoExceptionHandler()).build();

	private static final String PAO = "{\"tipo\":\"DESPESA\",\"descricao\":\"pao\",\"valor\":%s}";

	@Test
	@DisplayName("POST /transacoes: 201 se válida, 422 se violar regra, 400 se faltar campo")
	void criar() throws Exception {
		mvc.perform(post("/orcamento/transacoes").contentType(MediaType.APPLICATION_JSON).content(PAO.formatted("5.5")))
				.andExpect(status().isCreated()).andExpect(jsonPath("$.categoria").value("outros"));
		mvc.perform(post("/orcamento/transacoes").contentType(MediaType.APPLICATION_JSON).content(PAO.formatted("-1")))
				.andExpect(status().is(422));
		mvc.perform(post("/orcamento/transacoes").contentType(MediaType.APPLICATION_JSON).content("{}"))
				.andExpect(status().isBadRequest());
	}

	@Test
	@DisplayName("GET /resumo reflete o que foi gravado")
	void resumo() throws Exception {
		mvc.perform(post("/orcamento/transacoes").contentType(MediaType.APPLICATION_JSON).content(PAO.formatted("5.5")));
		mvc.perform(get("/orcamento/resumo")).andExpect(jsonPath("$.despesas").value(5.5));
	}

	@Test
	@DisplayName("voz desligada: /audio/voz responde 501 com mensagem clara")
	void vozDesligada() throws Exception {
		var semVoz = MockMvcBuilders.standaloneSetup(new OrcamentoController(servico, servico,
				new ComandoService((a, n) -> "x", t -> "y", null))).setControllerAdvice(new OrcamentoExceptionHandler()).build();
		semVoz.perform(multipart("/orcamento/comandos/audio/voz")
				.file(new MockMultipartFile("arquivo", "c.mp3", "audio/mpeg", new byte[] { 1 })))
				.andExpect(status().is(501)).andExpect(jsonPath("$.mensagem").exists());
	}

	@Test
	@DisplayName("falha do provedor de IA (áudio inválido, limite do plano) vira 502 com mensagem, não 500")
	void provedorFalha() throws Exception {
		var falha = MockMvcBuilders.standaloneSetup(new OrcamentoController(servico, servico,
				new ComandoService((a, n) -> {
					throw new ProvedorDeIaException("transcrição", new RuntimeException("429 limite"));
				}, t -> "y", null))).setControllerAdvice(new OrcamentoExceptionHandler()).build();
		falha.perform(multipart("/orcamento/comandos/audio")
				.file(new MockMultipartFile("arquivo", "c.webm", "audio/webm", new byte[] { 1 })))
				.andExpect(status().is(502)).andExpect(jsonPath("$.mensagem").value(org.hamcrest.Matchers.containsString("429")));
	}

	@Test
	@DisplayName("comandos: texto, áudio (JSON) e áudio com voz (audio/mpeg); áudio vazio é 400")
	void comandos() throws Exception {
		mvc.perform(post("/orcamento/comandos/texto").contentType(MediaType.APPLICATION_JSON).content("{\"texto\":\"oi\"}"))
				.andExpect(jsonPath("$.resposta").value("Você gastou pouco"));
		var audio = new MockMultipartFile("arquivo", "c.mp3", "audio/mpeg", new byte[] { 1, 2 });
		mvc.perform(multipart("/orcamento/comandos/audio").file(audio))
				.andExpect(jsonPath("$.transcricao").value("quanto gastei"));
		mvc.perform(multipart("/orcamento/comandos/audio/voz").file(audio))
				.andExpect(content().bytes(new byte[] { 7 }));
		mvc.perform(multipart("/orcamento/comandos/audio").file(new MockMultipartFile("arquivo", "v.mp3", "audio/mpeg",
				new byte[0]))).andExpect(status().isBadRequest());
	}

}
