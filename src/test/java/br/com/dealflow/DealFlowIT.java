package br.com.dealflow;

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

import br.com.dealflow.application.port.in.ConsultarOrcamento;
import br.com.dealflow.application.port.in.RegistrarTransacao;
import br.com.dealflow.domain.TipoTransacao;

/**
 * Integração com o Postgres local (infra/docker-compose.yml): sobe o contexto completo, com os beans
 * do Spring AI, e grava de verdade. Não chama o provedor de IA. Rode com {@code .\mvnw.cmd test "-Dtest=*IT"}.
 */
@SpringBootTest
class DealFlowIT {

	@Autowired
	private RegistrarTransacao registrar;

	@Autowired
	private ConsultarOrcamento consultar;

	@Autowired
	private JdbcTemplate jdbc;

	@BeforeEach
	void garanteQueEstaNoBancoDealflow() {
		assertThat(jdbc.queryForObject("select current_database()", String.class)).isEqualTo("dealflow");
	}

	@Test
	@DisplayName("grava no Postgres e consulta por categoria, com valor em 2 casas")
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
