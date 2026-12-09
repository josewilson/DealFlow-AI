package br.com.dealflow.adapter.in.web;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import br.com.dealflow.application.ComandoVazioException;
import br.com.dealflow.application.ProvedorDeIaException;
import br.com.dealflow.application.VozIndisponivelException;
import br.com.dealflow.domain.TransacaoInvalidaException;

/** Regra de negócio vira 422; comando vazio vira 400; voz desligada vira 501; falha do provedor de IA vira 502. */
@RestControllerAdvice(assignableTypes = OrcamentoController.class)
public class OrcamentoExceptionHandler {

	record Erro(int status, String mensagem) {
	}

	@ExceptionHandler(TransacaoInvalidaException.class)
	ResponseEntity<Erro> regraDeNegocio(TransacaoInvalidaException e) {
		return ResponseEntity.status(422).body(new Erro(422, e.getMessage()));
	}

	@ExceptionHandler(VozIndisponivelException.class)
	ResponseEntity<Erro> vozIndisponivel(VozIndisponivelException e) {
		return ResponseEntity.status(501).body(new Erro(501, e.getMessage()));
	}

	@ExceptionHandler(ProvedorDeIaException.class)
	ResponseEntity<Erro> provedorDeIa(ProvedorDeIaException e) {
		return ResponseEntity.status(502).body(new Erro(502, e.getMessage()));
	}

	@ExceptionHandler(ComandoVazioException.class)
	ResponseEntity<Erro> comandoVazio(ComandoVazioException e) {
		return ResponseEntity.badRequest().body(new Erro(400, e.getMessage()));
	}

}
