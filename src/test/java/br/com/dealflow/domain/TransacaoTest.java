package br.com.dealflow.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class TransacaoTest {

	private static final LocalDate HOJE = LocalDate.parse("2026-05-10");

	private static Transacao nova(TipoTransacao tipo, String desc, String cat, String valor, LocalDate data) {
		return Transacao.nova(tipo, desc, cat, valor == null ? null : new BigDecimal(valor), data, HOJE);
	}

	@Test
	@DisplayName("normaliza: valor em 2 casas, categoria minúscula, descrição sem espaços, data padrão = hoje")
	void normaliza() {
		Transacao t = nova(TipoTransacao.DESPESA, " Almoço ", "Alimentacao", "35.9", null);
		assertThat(t.valor()).isEqualByComparingTo("35.90");
		assertThat(t.valor().scale()).isEqualTo(2);
		assertThat(t.categoria()).isEqualTo("alimentacao");
		assertThat(t.descricao()).isEqualTo("Almoço");
		assertThat(t.data()).isEqualTo(HOJE);
	}

	@Test
	@DisplayName("categoria ausente vira 'outros'")
	void categoriaPadrao() {
		assertThat(nova(TipoTransacao.DESPESA, "uber", " ", "10", null).categoria()).isEqualTo("outros");
	}

	@Test
	@DisplayName("recusa valor zero, negativo ou ausente")
	void recusaValor() {
		for (String valor : new String[] { "0", "-1", null }) {
			assertThatThrownBy(() -> nova(TipoTransacao.DESPESA, "x", null, valor, null))
					.isInstanceOf(TransacaoInvalidaException.class).hasMessageContaining("maior que zero");
		}
	}

	@Test
	@DisplayName("recusa descrição vazia, tipo ausente e data futura; aceita hoje")
	void recusaOutros() {
		assertThatThrownBy(() -> nova(TipoTransacao.DESPESA, " ", null, "1", null)).hasMessageContaining("descrição");
		assertThatThrownBy(() -> nova(null, "x", null, "1", null)).hasMessageContaining("tipo");
		assertThatThrownBy(() -> nova(TipoTransacao.DESPESA, "x", null, "1", HOJE.plusDays(1)))
				.hasMessageContaining("futuro");
		assertThat(nova(TipoTransacao.DESPESA, "x", null, "1", HOJE).data()).isEqualTo(HOJE);
	}

}
