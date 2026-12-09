package br.com.pedidos.api.orcamento.adapter.out.persistence;

import java.util.List;

import org.springframework.stereotype.Component;

import br.com.pedidos.api.orcamento.application.port.out.Transacoes;
import br.com.pedidos.api.orcamento.domain.Transacao;

@Component
class TransacoesJpaAdapter implements Transacoes {

	private final TransacaoJpaRepository repositorio;

	TransacoesJpaAdapter(TransacaoJpaRepository repositorio) {
		this.repositorio = repositorio;
	}

	@Override
	public Transacao salvar(Transacao transacao) {
		return repositorio.save(new TransacaoJpaEntity(transacao)).paraDominio();
	}

	@Override
	public List<Transacao> todas() {
		return repositorio.findAll().stream().map(TransacaoJpaEntity::paraDominio).toList();
	}

}
