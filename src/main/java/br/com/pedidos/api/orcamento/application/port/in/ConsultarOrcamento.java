package br.com.pedidos.api.orcamento.application.port.in;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import br.com.pedidos.api.orcamento.domain.Transacao;

public interface ConsultarOrcamento {

	/** Todos os filtros são opcionais (null = sem filtro). Mais recentes primeiro. */
	List<Transacao> listar(String categoria, LocalDate de, LocalDate ate);

	Resumo resumir(LocalDate de, LocalDate ate);

	record Resumo(BigDecimal receitas, BigDecimal despesas, BigDecimal saldo,
			Map<String, BigDecimal> despesasPorCategoria) {
	}

}
