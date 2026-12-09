package br.com.dealflow.adapter;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.Clock;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import br.com.dealflow.adapter.out.ai.FerramentasOrcamento;
import br.com.dealflow.application.OrcamentoService;
import br.com.dealflow.application.port.out.Transacoes;
import br.com.dealflow.domain.Transacao;

class FerramentasOrcamentoTest {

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
	private final FerramentasOrcamento tools = new FerramentasOrcamento(servico, servico);

	@Test
	@DisplayName("as ferramentas da IA executam funções reais e devolvem erros como texto, sem lançar exceção")
	void ferramentas() {
		assertThat(tools.registrarTransacao("despesa", "café", "alimentacao", new BigDecimal("8"), null))
				.startsWith("Registrada");
		assertThat(guardadas).hasSize(1);
		assertThat(tools.registrarTransacao("DESPESA", "café", null, new BigDecimal("-8"), null)).startsWith("ERRO");
		assertThat(tools.registrarTransacao("emprestimo", "x", null, BigDecimal.ONE, null)).startsWith("ERRO");
		assertThat(tools.registrarTransacao("DESPESA", "x", null, BigDecimal.ONE, "ontem-ou-sei-la")).startsWith("ERRO");
		assertThat(guardadas).hasSize(1);
		assertThat(tools.consultarSaldo(null, null)).contains("saldo: -8.00");
		assertThat(tools.listarTransacoes("lazer", null, null)).isEqualTo("Nenhuma transação encontrada.");
	}

}
