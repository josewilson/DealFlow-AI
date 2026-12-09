package br.com.dealflow.application;

public class VozIndisponivelException extends RuntimeException {

	public VozIndisponivelException() {
		super("A voz do servidor está desligada nesta configuração; use /orcamento/comandos/audio (texto) e fale no cliente");
	}

}
