package br.com.pedidos.api.orcamento.adapter.out.persistence;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import br.com.pedidos.api.orcamento.domain.TipoTransacao;
import br.com.pedidos.api.orcamento.domain.Transacao;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "transacao_orcamento")
class TransacaoJpaEntity {

	@Id
	private UUID id;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 10)
	private TipoTransacao tipo;

	@Column(nullable = false)
	private String descricao;

	@Column(nullable = false)
	private String categoria;

	@Column(nullable = false, precision = 19, scale = 2)
	private BigDecimal valor;

	@Column(nullable = false)
	private LocalDate data;

	protected TransacaoJpaEntity() {
	}

	TransacaoJpaEntity(Transacao t) {
		this.id = t.id();
		this.tipo = t.tipo();
		this.descricao = t.descricao();
		this.categoria = t.categoria();
		this.valor = t.valor();
		this.data = t.data();
	}

	Transacao paraDominio() {
		return new Transacao(id, tipo, descricao, categoria, valor, data);
	}

}
