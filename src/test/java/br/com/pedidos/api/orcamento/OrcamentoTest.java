package br.com.pedidos.api.orcamento;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import br.com.pedidos.api.orcamento.adapter.in.web.OrcamentoController;
import br.com.pedidos.api.orcamento.adapter.in.web.OrcamentoExceptionHandler;
import br.com.pedidos.api.orcamento.adapter.out.ai.FerramentasOrcamento;
import br.com.pedidos.api.orcamento.application.ComandoService;
import br.com.pedidos.api.orcamento.application.OrcamentoService;
import br.com.pedidos.api.orcamento.application.port.out.Transacoes;
import br.com.pedidos.api.orcamento.domain.TipoTransacao;
import br.com.pedidos.api.orcamento.domain.Transacao;

/** Sem Spring context, sem banco e sem OpenAI: IA e persistência são substituídas por fakes em memória. */
class OrcamentoTest {

	private static final Clock RELOGIO = Clock.fixed(Instant.parse("2026-05-10T12:00:00Z"), ZoneOffset.UTC);

	private final List<Transacao> guardadas = new ArrayList<>();
	private final Transacoes memoria = new Transacoes() {
		public Transacao salvar(Transacao t) {
			guardadas.add(t);
			return t;
		}

		public List<Transacao> todas() {
			return guardadas;
		}
	};
	private final OrcamentoService servico = new OrcamentoService(memoria, RELOGIO);

	private void despesa(String desc, String cat, String valor, String data) {
		servico.registrar(TipoTransacao.DESPESA, desc, cat, new BigDecimal(valor), LocalDate.parse(data));
	}

	@Test
	@DisplayName("registra com valor em 2 casas, categoria minúscula e data de hoje por padrão")
	void registraNormalizando() {
		Transacao t = servico.registrar(TipoTransacao.DESPESA, " Almoço ", "Alimentacao", new BigDecimal("35.9"), null);
		assertThat(t.valor()).isEqualByComparingTo("35.90").extracting(BigDecimal::scale).isEqualTo(2);
		assertThat(t.categoria()).isEqualTo("alimentacao");
		assertThat(t.descricao()).isEqualTo("Almoço");
		assertThat(t.data()).isEqualTo(LocalDate.parse("2026-05-10"));
	}

	@Test
	@DisplayName("recusa valor zero/negativo, descrição vazia, tipo ausente e data futura")
	void validacoes() {
		assertThatThrownBy(() -> servico.registrar(TipoTransacao.DESPESA, "x", null, BigDecimal.ZERO, null))
				.hasMessageContaining("maior que zero");
		assertThatThrownBy(() -> servico.registrar(TipoTransacao.DESPESA, "x", null, new BigDecimal("-1"), null))
				.hasMessageContaining("maior que zero");
		assertThatThrownBy(() -> servico.registrar(TipoTransacao.DESPESA, " ", null, BigDecimal.ONE, null))
				.hasMessageContaining("descrição");
		assertThatThrownBy(() -> servico.registrar(null, "x", null, BigDecimal.ONE, null)).hasMessageContaining("tipo");
		assertThatThrownBy(() -> servico.registrar(TipoTransacao.DESPESA, "x", null, BigDecimal.ONE,
				LocalDate.parse("2026-05-11"))).hasMessageContaining("futuro");
		assertThat(guardadas).isEmpty();
	}

	@Test
	@DisplayName("resumo calcula saldo e despesas por categoria no período; sem categoria vira 'outros'")
	void resumo() {
		servico.registrar(TipoTransacao.RECEITA, "salário", "salario", new BigDecimal("1000"), LocalDate.parse("2026-05-01"));
		despesa("almoço", "alimentacao", "30", "2026-05-02");
		despesa("jantar", "alimentacao", "20.50", "2026-05-03");
		despesa("uber", null, "10", "2026-05-04");
		despesa("antigo", "lazer", "99", "2026-04-01");

		var r = servico.resumir(LocalDate.parse("2026-05-01"), null);
		assertThat(r.receitas()).isEqualByComparingTo("1000");
		assertThat(r.despesas()).isEqualByComparingTo("60.50");
		assertThat(r.saldo()).isEqualByComparingTo("939.50");
		assertThat(r.despesasPorCategoria()).containsOnlyKeys("alimentacao", "outros");
		assertThat(servico.listar("ALIMENTACAO", null, null)).hasSize(2);
	}

	@Test
	@DisplayName("fluxo áudio -> texto -> IA -> resposta usa a transcrição como comando")
	void fluxoDeAudio() {
		var comando = new ComandoService((audio, nome) -> "gastei 10 no uber",
				texto -> "Resposta para: " + texto, texto -> texto.getBytes());
		var r = comando.porAudio(new byte[] { 1 }, "a.mp3");
		assertThat(r.transcricao()).isEqualTo("gastei 10 no uber");
		assertThat(r.resposta()).isEqualTo("Resposta para: gastei 10 no uber");
		assertThat(comando.falar("oi")).isEqualTo("oi".getBytes());
		assertThatThrownBy(() -> comando.porAudio(new byte[0], "a.mp3")).hasMessageContaining("vazio");
		assertThatThrownBy(() -> comando.porTexto("  ")).hasMessageContaining("vazio");
	}

	@Test
	@DisplayName("ferramentas da IA executam funções reais e devolvem erro como texto")
	void ferramentas() {
		var tools = new FerramentasOrcamento(servico, servico);
		assertThat(tools.registrarTransacao("despesa", "café", "alimentacao", new BigDecimal("8"), null))
				.startsWith("Registrada");
		assertThat(guardadas).hasSize(1);
		assertThat(tools.registrarTransacao("DESPESA", "café", null, new BigDecimal("-8"), null)).startsWith("ERRO");
		assertThat(tools.registrarTransacao("emprestimo", "x", null, BigDecimal.ONE, null)).startsWith("ERRO");
		assertThat(tools.consultarSaldo(null, null)).contains("saldo: -8.00");
		assertThat(tools.listarTransacoes("lazer", null, null)).isEqualTo("Nenhuma transação encontrada.");
	}

	private final MockMvc mvc = MockMvcBuilders
			.standaloneSetup(new OrcamentoController(servico, servico,
					new ComandoService((audio, nome) -> "quanto gastei", t -> "Você gastou pouco", t -> new byte[] { 7 })))
			.setControllerAdvice(new OrcamentoExceptionHandler()).build();

	@Test
	@DisplayName("HTTP: cria transação (201), recusa inválida (422), upload de áudio e voz")
	void http() throws Exception {
		mvc.perform(post("/orcamento/transacoes").contentType(MediaType.APPLICATION_JSON)
				.content("{\"tipo\":\"DESPESA\",\"descricao\":\"pão\",\"valor\":5.5}"))
				.andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isCreated());
		mvc.perform(post("/orcamento/transacoes").contentType(MediaType.APPLICATION_JSON)
				.content("{\"tipo\":\"DESPESA\",\"descricao\":\"pão\",\"valor\":-1}"))
				.andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().is(422));
		mvc.perform(get("/orcamento/resumo")).andExpect(
				org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.despesas").value(5.5));
		var audio = new MockMultipartFile("arquivo", "c.mp3", "audio/mpeg", new byte[] { 1, 2 });
		mvc.perform(multipart("/orcamento/comandos/audio").file(audio))
				.andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.resposta")
						.value("Você gastou pouco"));
		mvc.perform(multipart("/orcamento/comandos/audio/voz").file(audio))
				.andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.content()
						.bytes(new byte[] { 7 }));
	}

}
