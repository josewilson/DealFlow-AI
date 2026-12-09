package br.com.dealflow.adapter.in.web;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import br.com.dealflow.application.ComandoVazioException;
import br.com.dealflow.application.VozIndisponivelException;
import br.com.dealflow.domain.TransacaoInvalidaException;

/** Regra de negócio vira 422; comando vazio vira 400; voz desligada vira 501. */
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

	@ExceptionHandler(ComandoVazioException.class)
	ResponseEntity<Erro> comandoVazio(ComandoVazioException e) {
		return ResponseEntity.badRequest().body(new Erro(400, e.getMessage()));
	}

}
