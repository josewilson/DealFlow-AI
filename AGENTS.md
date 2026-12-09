# AGENTS.md

Fonte principal das regras do projeto, válida para qualquer agente de código. O `CLAUDE.md` importa este arquivo.

## Objetivo do serviço

API de orçamento pessoal por voz: recebe áudio, transcreve, usa IA para entender a intenção, executa funções reais (registrar e consultar transações) e responde em texto ou voz.

## Stack

Java 21, Spring Boot 4.1.1, Spring AI 2.0.1 (provedor Groq, via protocolo compatível com OpenAI), Spring Data JPA + PostgreSQL, Bean Validation. Maven, sempre pelo wrapper. Pacote base: `br.com.dealflow`.

## Comandos (PowerShell; em Linux/macOS use `./mvnw`)

| Ação | Comando |
|---|---|
| Testes unitários (sem banco e sem provedor de IA) | `.\mvnw.cmd test` |
| Testes de integração `*IT` (exigem o Postgres) | `.\mvnw.cmd test "-Dtest=*IT"` |
| Subir a aplicação | `.\mvnw.cmd spring-boot:run` |
| Subir o banco | `docker compose -f infra/docker-compose.yml up -d postgres` |

## Arquitetura hexagonal

```
adapter.in.web  ─┐
                 ├─►  application  ─►  domain
adapter.out.*   ─┘
config  (único lugar que conhece adapters e casos de uso ao mesmo tempo)
```

- `domain` e `application` são Java puro: sem `org.springframework.*`, `jakarta.*` nem Lombok. O domínio não usa `double`/`float`.
- A IA e a persistência são portas de saída (`Assistente`, `Transcritor`, `Sintetizador`, `Transacoes`) implementadas em `adapter.out.*`.
- As ferramentas do Tool Calling (`FerramentasOrcamento`) só traduzem parâmetros e delegam aos casos de uso; erros voltam como texto `ERRO: ...`.
- Um adapter nunca chama outro adapter. Os beans são montados em `config`.
- `ArquiteturaTest` verifica essas regras e a lista de dependências do `pom.xml`. Se falhar, corrija o código.

## Convenções

- Dinheiro é `BigDecimal` com escala 2; compare com `compareTo`.
- Sem Lombok. Nenhuma dependência nova sem pedir (ela entra também em `ArquiteturaTest`).
- Testes `*Test` rodam sem banco e sem chamar nenhum provedor de IA; testes `*IT` só rodam por execução explícita.
- A chave do Groq vem só da variável `GROQ_API_KEY`. Nunca em arquivo.
- Não faça commit nem push sem pedido explícito.
