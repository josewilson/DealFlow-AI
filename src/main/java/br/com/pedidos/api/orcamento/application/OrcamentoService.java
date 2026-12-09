package br.com.pedidos.api.orcamento.application;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import br.com.pedidos.api.orcamento.application.port.in.ConsultarOrcamento;
import br.com.pedidos.api.orcamento.application.port.in.RegistrarTransacao;
import br.com.pedidos.api.orcamento.application.port.out.Transacoes;
import br.com.pedidos.api.orcamento.domain.TipoTransacao;
import br.com.pedidos.api.orcamento.domain.Transacao;

public class OrcamentoService implements RegistrarTransacao, ConsultarOrcamento {

	private final Transacoes transacoes;
	private final Clock relogio;

	public OrcamentoService(Transacoes transacoes, Clock relogio) {
		this.transacoes = transacoes;
		this.relogio = relogio;
	}

	@Override
	public Transacao registrar(TipoTransacao tipo, String descricao, String categoria, BigDecimal valor,
			LocalDate data) {
		return transacoes.salvar(Transacao.nova(tipo, descricao, categoria, valor, data, LocalDate.now(relogio)));
	}

	// ponytail: filtra em memória; com muitas transações, mover o filtro para a query do adapter.
	@Override
	public List<Transacao> listar(String categoria, LocalDate de, LocalDate ate) {
		String cat = categoria == null || categoria.isBlank() ? null : categoria.strip();
		return transacoes.todas().stream()
				.filter(t -> cat == null || t.categoria().equalsIgnoreCase(cat))
				.filter(t -> de == null || !t.data().isBefore(de))
				.filter(t -> ate == null || !t.data().isAfter(ate))
				.sorted(Comparator.comparing(Transacao::data).reversed())
				.toList();
	}

	@Override
	public Resumo resumir(LocalDate de, LocalDate ate) {
		BigDecimal receitas = BigDecimal.ZERO.setScale(2);
		BigDecimal despesas = BigDecimal.ZERO.setScale(2);
		Map<String, BigDecimal> porCategoria = new TreeMap<>();
		for (Transacao t : listar(null, de, ate)) {
			if (t.tipo() == TipoTransacao.RECEITA) {
				receitas = receitas.add(t.valor());
			} else {
				despesas = despesas.add(t.valor());
				porCategoria.merge(t.categoria(), t.valor(), BigDecimal::add);
			}
		}
		return new Resumo(receitas, despesas, receitas.subtract(despesas), porCategoria);
	}

}
