package br.com.dealflow.application.port.out;

import java.util.List;

import br.com.dealflow.domain.Transacao;

public interface Transacoes {

	Transacao salvar(Transacao transacao);

	List<Transacao> todas();

}
