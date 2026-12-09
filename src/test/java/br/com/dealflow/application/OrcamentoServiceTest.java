package br.com.dealflow.application;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import br.com.dealflow.application.port.out.Transacoes;
import br.com.dealflow.domain.TipoTransacao;
import br.com.dealflow.domain.Transacao;

class OrcamentoServiceTest {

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
	private final OrcamentoService servico = new OrcamentoService(memoria,
			Clock.fixed(Instant.parse("2026-05-10T12:00:00Z"), ZoneOffset.UTC));

	private void gasto(String desc, String cat, String valor, String data) {
		servico.registrar(TipoTransacao.DESPESA, desc, cat, new BigDecimal(valor), LocalDate.parse(data));
	}

	@Test
	@DisplayName("transação inválida não é gravada")
	void invalidaNaoGrava() {
		try {
			servico.registrar(TipoTransacao.DESPESA, "x", null, BigDecimal.ZERO, null);
		} catch (IllegalArgumentException esperado) {
			// ok
		}
		assertThat(guardadas).isEmpty();
	}

	@Test
	@DisplayName("resumo calcula receitas, despesas, saldo e despesas por categoria dentro do período")
	void resumo() {
		servico.registrar(TipoTransacao.RECEITA, "salário", "salario", new BigDecimal("1000"),
				LocalDate.parse("2026-05-01"));
		gasto("almoço", "alimentacao", "30", "2026-05-02");
		gasto("jantar", "alimentacao", "20.50", "2026-05-03");
		gasto("uber", null, "10", "2026-05-04");
		gasto("antigo", "lazer", "99", "2026-04-01");

		var r = servico.resumir(LocalDate.parse("2026-05-01"), null);

		assertThat(r.receitas()).isEqualByComparingTo("1000");
		assertThat(r.despesas()).isEqualByComparingTo("60.50");
		assertThat(r.saldo()).isEqualByComparingTo("939.50");
		assertThat(r.despesasPorCategoria()).containsOnlyKeys("alimentacao", "outros");
	}

	@Test
	@DisplayName("listar filtra por categoria (sem diferenciar maiúsculas) e período, mais recentes primeiro")
	void listar() {
		gasto("a", "alimentacao", "1", "2026-05-01");
		gasto("b", "alimentacao", "2", "2026-05-05");
		gasto("c", "lazer", "3", "2026-05-06");

		assertThat(servico.listar("ALIMENTACAO", null, null)).extracting(Transacao::descricao).containsExactly("b", "a");
		assertThat(servico.listar(null, LocalDate.parse("2026-05-05"), LocalDate.parse("2026-05-05")))
				.extracting(Transacao::descricao).containsExactly("b");
	}

}
