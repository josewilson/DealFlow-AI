package br.com.pedidos.api.orcamento;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import br.com.pedidos.api.orcamento.application.port.in.ConsultarOrcamento;
import br.com.pedidos.api.orcamento.application.port.in.RegistrarTransacao;
import br.com.pedidos.api.orcamento.domain.TipoTransacao;

/**
 * Integração com o Postgres local: contexto completo (inclui os beans do Spring AI) e persistência real.
 * Não chama a OpenAI. Execute com {@code .\mvnw.cmd test "-Dtest=*IT"}.
 */
@SpringBootTest
class OrcamentoIT {

	@Autowired
	private RegistrarTransacao registrar;

	@Autowired
	private ConsultarOrcamento consultar;

	@Autowired
	private JdbcTemplate jdbc;

	@BeforeEach
	void garanteQueEstaNoBancoPedidos() {
		assertThat(jdbc.queryForObject("select current_database()", String.class)).isEqualTo("pedidos");
	}

	@Test
	@DisplayName("grava no Postgres e consulta por categoria única, com valor em 2 casas")
	void gravaEConsulta() {
		String categoria = "it-" + UUID.randomUUID();
		var t = registrar.registrar(TipoTransacao.DESPESA, "teste de integração", categoria, new BigDecimal("12.5"),
				LocalDate.now());

		var achadas = consultar.listar(categoria, null, null);

		assertThat(achadas).hasSize(1);
		assertThat(achadas.get(0).id()).isEqualTo(t.id());
		assertThat(achadas.get(0).valor()).isEqualByComparingTo("12.50");
		assertThat(consultar.resumir(null, null).despesasPorCategoria()).containsKey(categoria);
	}

}
