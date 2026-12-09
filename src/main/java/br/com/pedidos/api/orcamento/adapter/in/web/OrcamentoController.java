package br.com.pedidos.api.orcamento.adapter.in.web;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import br.com.pedidos.api.orcamento.application.port.in.ConsultarOrcamento;
import br.com.pedidos.api.orcamento.application.port.in.ConsultarOrcamento.Resumo;
import br.com.pedidos.api.orcamento.application.port.in.ProcessarComando;
import br.com.pedidos.api.orcamento.application.port.in.ProcessarComando.Resultado;
import br.com.pedidos.api.orcamento.application.port.in.RegistrarTransacao;
import br.com.pedidos.api.orcamento.domain.TipoTransacao;
import br.com.pedidos.api.orcamento.domain.Transacao;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

@RestController
@RequestMapping("/orcamento")
public class OrcamentoController {

	public record TransacaoRequest(@NotNull TipoTransacao tipo, @NotBlank String descricao, String categoria,
			@NotNull BigDecimal valor, LocalDate data) {
	}

	public record ComandoTextoRequest(@NotBlank String texto) {
	}

	private final RegistrarTransacao registrar;
	private final ConsultarOrcamento consultar;
	private final ProcessarComando comando;

	public OrcamentoController(RegistrarTransacao registrar, ConsultarOrcamento consultar, ProcessarComando comando) {
		this.registrar = registrar;
		this.consultar = consultar;
		this.comando = comando;
	}

	@PostMapping("/transacoes")
	@org.springframework.web.bind.annotation.ResponseStatus(HttpStatus.CREATED)
	public Transacao criar(@Valid @RequestBody TransacaoRequest r) {
		return registrar.registrar(r.tipo(), r.descricao(), r.categoria(), r.valor(), r.data());
	}

	@GetMapping("/transacoes")
	public List<Transacao> listar(@RequestParam(required = false) String categoria,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate de,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate ate) {
		return consultar.listar(categoria, de, ate);
	}

	@GetMapping("/resumo")
	public Resumo resumo(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate de,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate ate) {
		return consultar.resumir(de, ate);
	}

	/** Comando em texto: mesmo fluxo do áudio, sem a etapa de transcrição (bom para testar sem microfone). */
	@PostMapping("/comandos/texto")
	public Resultado porTexto(@Valid @RequestBody ComandoTextoRequest r) {
		return comando.porTexto(r.texto());
	}

	/** Fluxo principal: áudio -> texto -> IA + funções -> resposta em texto. */
	@PostMapping(value = "/comandos/audio", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public Resultado porAudio(@RequestParam("arquivo") MultipartFile arquivo) throws IOException {
		return comando.porAudio(arquivo.getBytes(), arquivo.getOriginalFilename());
	}

	/** Mesmo fluxo, mas devolve a resposta falada (audio/mpeg). A transcrição vai no cabeçalho X-Transcricao. */
	@PostMapping(value = "/comandos/audio/voz", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public ResponseEntity<byte[]> porAudioComVoz(@RequestParam("arquivo") MultipartFile arquivo) throws IOException {
		Resultado r = comando.porAudio(arquivo.getBytes(), arquivo.getOriginalFilename());
		return ResponseEntity.ok().contentType(MediaType.valueOf("audio/mpeg"))
				.header("X-Transcricao", java.net.URLEncoder.encode(r.transcricao(), java.nio.charset.StandardCharsets.UTF_8))
				.body(comando.falar(r.resposta()));
	}

}
