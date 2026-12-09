package br.com.dealflow.application.port.in;

import java.math.BigDecimal;
import java.time.LocalDate;

import br.com.dealflow.domain.TipoTransacao;
import br.com.dealflow.domain.Transacao;

public interface RegistrarTransacao {

	Transacao registrar(TipoTransacao tipo, String descricao, String categoria, BigDecimal valor, LocalDate data);

}
