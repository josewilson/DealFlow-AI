# API de Orçamento por Voz (Spring Boot + Spring AI)

API que recebe um **comando de voz** sobre finanças pessoais, entende a intenção com IA, executa **funções reais** (registrar e consultar transações) e responde em texto, e opcionalmente em voz. Convive, no mesmo projeto, com a API de pedidos original (`/pedidos`).

## Fluxo principal

```
áudio (multipart) → Transcritor (OpenAI whisper-1) → texto
   → Assistente (ChatClient + Tool Calling) → registrarTransacao / listarTransacoes / consultarSaldo
   → resposta em texto → (opcional) Sintetizador (OpenAI tts-1) → audio/mpeg
```

Arquitetura hexagonal, no pacote `br.com.pedidos.api.orcamento`: `domain` e `application` em Java puro; a IA é uma *porta de saída* (`Assistente`, `Transcritor`, `Sintetizador`) implementada em `adapter.out.ai`; as ferramentas da IA (`FerramentasOrcamento`) apenas delegam aos casos de uso. A montagem dos beans fica em `config/OrcamentoConfig`.

## Melhoria implementada

**Validações antes de salvar** (regras no domínio, `Transacao.nova`), mais **novas consultas** (por categoria, período e resumo com saldo e despesas por categoria):
- valor deve ser maior que zero (e é normalizado para 2 casas, `BigDecimal`);
- descrição e tipo obrigatórios; data não pode estar no futuro (sem data = hoje);
- categoria vazia vira `outros`.

Se a IA tentar registrar algo inválido, a ferramenta devolve `ERRO: ...` e a IA explica o problema à pessoa em vez de gravar. Pela API REST a mesma recusa vira HTTP 422.

## Tecnologias

Java 21, Spring Boot 4.1.1, Spring AI 2.0.1 (OpenAI: chat, transcrição e fala), Spring Data JPA + PostgreSQL, Bean Validation, JUnit 5/AssertJ/MockMvc.

## Como executar

1. Banco: `docker compose -f infra/docker-compose.yml up -d postgres`
2. Chave da OpenAI (nunca no código): `$env:OPENAI_API_KEY = "sk-..."` (PowerShell)
3. `.\mvnw.cmd spring-boot:run` (porta 8080)

Modelos e voz podem ser trocados em `src/main/resources/application.yml` (`spring.ai.openai.*`).

## Endpoints

| Método | Rota | O que faz |
|---|---|---|
| POST | `/orcamento/comandos/audio` | **Fluxo principal.** Campo multipart `arquivo` (mp3/wav/m4a...). Retorna `{transcricao, resposta}` |
| POST | `/orcamento/comandos/audio/voz` | Igual, mas retorna a resposta falada (`audio/mpeg`); a transcrição vai no cabeçalho `X-Transcricao` (URL-encoded) |
| POST | `/orcamento/comandos/texto` | `{"texto": "..."}`: mesmo fluxo sem a transcrição (testar sem microfone) |
| POST | `/orcamento/transacoes` | Cria transação (201; 422 se inválida) |
| GET | `/orcamento/transacoes?categoria=&de=&ate=` | Lista transações (datas `AAAA-MM-DD`) |
| GET | `/orcamento/resumo?de=&ate=` | Receitas, despesas, saldo e despesas por categoria |

## Como testar o fluxo principal

```powershell
# texto (mais fácil)
curl.exe -X POST localhost:8080/orcamento/comandos/texto -H "Content-Type: application/json" `
  -d '{\"texto\":\"gastei 35 reais e 90 no almoço hoje\"}'

# áudio
curl.exe -X POST localhost:8080/orcamento/comandos/audio -F "arquivo=@comando.mp3"

# conferir o que foi gravado
curl.exe localhost:8080/orcamento/resumo
```

Exemplos de falas: "recebi 3000 de salário", "quanto gastei com alimentação este mês?", "qual meu saldo?", "gastei zero no mercado" (a IA explica a recusa).

### Testes automatizados

`.\mvnw.cmd test` roda tudo sem banco e **sem chamar a OpenAI**: `OrcamentoTest` cobre validações, resumo, o fluxo áudio→texto→resposta (com fakes das portas de IA), as ferramentas e o contrato HTTP. `ArquiteturaTest` guarda as regras da arquitetura.

## O que aprendi

- Tool Calling: a IA não executa nada sozinha; ela *pede* a chamada de um método que eu escrevo, e as regras de negócio continuam no meu domínio.
- Manter a IA atrás de portas deixa o fluxo testável sem rede nem custo.
- Erro de ferramenta devolvido como texto permite à IA se corrigir e explicar para a pessoa.
- A transcrição depende da extensão do arquivo; por isso o nome original é repassado.
