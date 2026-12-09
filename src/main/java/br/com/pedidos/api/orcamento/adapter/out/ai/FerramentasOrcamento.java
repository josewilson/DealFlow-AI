package br.com.pedidos.api.orcamento.adapter.out.ai;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;

import br.com.pedidos.api.orcamento.application.port.in.ConsultarOrcamento;
import br.com.pedidos.api.orcamento.application.port.in.ConsultarOrcamento.Resumo;
import br.com.pedidos.api.orcamento.application.port.in.RegistrarTransacao;
import br.com.pedidos.api.orcamento.domain.TipoTransacao;
import br.com.pedidos.api.orcamento.domain.Transacao;

/**
 * Funções reais que a IA pode chamar (Tool Calling). Só traduzem parâmetros e
 * delegam aos casos de uso; erros de validação voltam como texto para a IA explicar à pessoa.
 */
public class FerramentasOrcamento {

	private final RegistrarTransacao registrar;
	private final ConsultarOrcamento consultar;

	public FerramentasOrcamento(RegistrarTransacao registrar, ConsultarOrcamento consultar) {
		this.registrar = registrar;
		this.consultar = consultar;
	}

	@Tool(description = "Registra uma receita ou despesa. Use quando a pessoa disser que gastou, pagou, recebeu ou ganhou algo.")
	public String registrarTransacao(
			@ToolParam(description = "RECEITA (dinheiro que entra) ou DESPESA (dinheiro que sai)") String tipo,
			@ToolParam(description = "Descrição curta, ex.: almoço, salário") String descricao,
			@ToolParam(description = "Categoria, ex.: alimentacao, transporte, moradia, lazer, salario", required = false) String categoria,
			@ToolParam(description = "Valor positivo em reais, ex.: 35.90") BigDecimal valor,
			@ToolParam(description = "Data no formato AAAA-MM-DD; omita para hoje", required = false) String data) {
		try {
			Transacao t = registrar.registrar(TipoTransacao.valueOf(tipo.strip().toUpperCase()), descricao, categoria,
					valor, data == null || data.isBlank() ? null : LocalDate.parse(data));
			return "Registrada: " + resumo(t);
		} catch (RuntimeException e) {
			return "ERRO: não registrou. " + e.getMessage();
		}
	}

	@Tool(description = "Lista transações, da mais recente para a mais antiga, com filtros opcionais por categoria e período.")
	public String listarTransacoes(
			@ToolParam(description = "Categoria", required = false) String categoria,
			@ToolParam(description = "Data inicial AAAA-MM-DD", required = false) String de,
			@ToolParam(description = "Data final AAAA-MM-DD", required = false) String ate) {
		try {
			List<Transacao> lista = consultar.listar(categoria, data(de), data(ate));
			return lista.isEmpty() ? "Nenhuma transação encontrada."
					: String.join("\n", lista.stream().limit(20).map(FerramentasOrcamento::resumo).toList());
		} catch (RuntimeException e) {
			return "ERRO: " + e.getMessage();
		}
	}

	@Tool(description = "Calcula total de receitas, total de despesas, saldo e despesas por categoria em um período opcional.")
	public String consultarSaldo(
			@ToolParam(description = "Data inicial AAAA-MM-DD", required = false) String de,
			@ToolParam(description = "Data final AAAA-MM-DD", required = false) String ate) {
		try {
			Resumo r = consultar.resumir(data(de), data(ate));
			return "Receitas: " + r.receitas() + "; despesas: " + r.despesas() + "; saldo: " + r.saldo()
					+ "; despesas por categoria: " + r.despesasPorCategoria();
		} catch (RuntimeException e) {
			return "ERRO: " + e.getMessage();
		}
	}

	private static LocalDate data(String texto) {
		return texto == null || texto.isBlank() ? null : LocalDate.parse(texto.strip());
	}

	private static String resumo(Transacao t) {
		return t.data() + " " + t.tipo() + " R$ " + t.valor() + " (" + t.categoria() + ") " + t.descricao();
	}

}
