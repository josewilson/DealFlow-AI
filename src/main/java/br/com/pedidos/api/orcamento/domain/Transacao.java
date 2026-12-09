package br.com.pedidos.api.orcamento.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.UUID;

/** Receita ou despesa. Valor sempre positivo, com 2 casas; o sinal vem do tipo. */
public record Transacao(UUID id, TipoTransacao tipo, String descricao, String categoria, BigDecimal valor,
		LocalDate data) {

	public static final String CATEGORIA_PADRAO = "outros";

	/** Valida e cria uma transação nova. {@code hoje} é injetado para a regra "data não pode ser futura" ser testável. */
	public static Transacao nova(TipoTransacao tipo, String descricao, String categoria, BigDecimal valor,
			LocalDate data, LocalDate hoje) {
		if (tipo == null) {
			throw new TransacaoInvalidaException("O tipo da transação é obrigatório (RECEITA ou DESPESA)");
		}
		if (descricao == null || descricao.isBlank()) {
			throw new TransacaoInvalidaException("A descrição da transação é obrigatória");
		}
		if (valor == null || valor.compareTo(BigDecimal.ZERO) <= 0) {
			throw new TransacaoInvalidaException("O valor da transação deve ser maior que zero");
		}
		LocalDate dia = data == null ? hoje : data;
		if (dia.isAfter(hoje)) {
			throw new TransacaoInvalidaException("A data da transação não pode estar no futuro");
		}
		String cat = categoria == null || categoria.isBlank() ? CATEGORIA_PADRAO : categoria.strip().toLowerCase();
		return new Transacao(UUID.randomUUID(), tipo, descricao.strip(), cat, valor.setScale(2, RoundingMode.HALF_UP),
				dia);
	}

}
