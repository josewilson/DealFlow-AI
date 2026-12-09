package br.com.pedidos.api.orcamento.application.port.in;

import java.math.BigDecimal;
import java.time.LocalDate;

import br.com.pedidos.api.orcamento.domain.TipoTransacao;
import br.com.pedidos.api.orcamento.domain.Transacao;

public interface RegistrarTransacao {

	Transacao registrar(TipoTransacao tipo, String descricao, String categoria, BigDecimal valor, LocalDate data);

}
