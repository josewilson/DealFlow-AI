package br.com.dealflow.application;

/** O provedor de IA (transcrição, chat ou voz) falhou ou recusou o pedido: limite do plano, áudio inválido, chave... */
public class ProvedorDeIaException extends RuntimeException {

	public ProvedorDeIaException(String etapa, Throwable causa) {
		super("Falha do provedor de IA na etapa de " + etapa + ": " + resumo(causa), causa);
	}

	private static String resumo(Throwable causa) {
		String m = causa.getMessage() == null ? causa.getClass().getSimpleName() : causa.getMessage();
		return m.length() > 200 ? m.substring(0, 200) + "..." : m;
	}

}
