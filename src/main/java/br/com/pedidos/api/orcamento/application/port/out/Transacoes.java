package br.com.pedidos.api.orcamento.application.port.out;

import java.util.List;

import br.com.pedidos.api.orcamento.domain.Transacao;

public interface Transacoes {

	Transacao salvar(Transacao transacao);

	List<Transacao> todas();

}
