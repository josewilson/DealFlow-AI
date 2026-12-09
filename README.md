<div align="center">

# 🎙️ DealFlow AI

**Orçamento pessoal por voz: fale, a IA entende, executa e responde. 100% gratuito de rodar.**

API REST inteligente com Spring Boot e Spring AI que transforma comandos de voz em transações financeiras reais.

![Java](https://img.shields.io/badge/Java-21-ED8B00?logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.1.1-6DB33F?logo=springboot&logoColor=white)
![Spring AI](https://img.shields.io/badge/Spring%20AI-2.0.1-6DB33F?logo=spring&logoColor=white)
![Groq](https://img.shields.io/badge/IA-Groq%20(gratuito)-F55036)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-16-4169E1?logo=postgresql&logoColor=white)
![Maven](https://img.shields.io/badge/Maven-wrapper-C71A36?logo=apachemaven&logoColor=white)
![Docker](https://img.shields.io/badge/Docker-compose-2496ED?logo=docker&logoColor=white)
![Arquitetura](https://img.shields.io/badge/arquitetura-hexagonal-blueviolet)
![Testes](https://img.shields.io/badge/testes-22%20unit%C3%A1rios%20%2B%201%20integra%C3%A7%C3%A3o-brightgreen)

[Visão geral](#-visão-geral) · [Fluxo](#-fluxo-principal) · [Arquitetura](#-arquitetura) · [Executar](#-como-executar) · [Voz](#-voz-gratuita-no-navegador) · [API](#-endpoints) · [Testes](#-testes) · [Aprendizados](#-o-que-aprendi)

</div>

---

## 📌 Visão geral

A pessoa fala (ou grava um áudio): *"gastei 35 reais e 90 no almoço hoje"*. A aplicação:

1. **transcreve** o áudio em texto (Whisper no Groq);
2. usa um **LLM** (`ChatClient`) para entender a intenção;
3. o modelo chama **funções reais** da aplicação via **Tool Calling** (registrar, listar, consultar saldo);
4. as **regras de negócio** do domínio validam e gravam no PostgreSQL;
5. gera a **resposta final** em texto, que o navegador **fala em voz alta** (Web Speech API).

> O ponto central do projeto não é "usar IA", e sim **conectar a IA a uma aplicação real** sem misturar responsabilidades: a IA decide *o que* fazer, o código decide *se pode* e *como* fazer.

## 🔄 Fluxo principal

```mermaid
sequenceDiagram
    autonumber
    actor U as Pessoa usuária
    participant API as OrcamentoController
    participant CS as ComandoService
    participant T as Transcritor (Whisper)
    participant A as Assistente (ChatClient + LLM)
    participant F as FerramentasOrcamento (@Tool)
    participant O as OrcamentoService
    participant D as Transacao (domínio)
    participant DB as PostgreSQL

    U->>API: POST /orcamento/comandos/audio (arquivo)
    API->>CS: porAudio(bytes, nome)
    CS->>T: transcrever(áudio)
    T-->>CS: "gastei 35,90 no almoço hoje"
    CS->>A: responder(texto)
    A->>F: registrarTransacao(DESPESA, almoço, 35.90, hoje)
    F->>O: registrar(...)
    O->>D: Transacao.nova(...) valida regras
    D-->>O: transação válida
    O->>DB: salvar
    F-->>A: "Registrada: ..." (ou "ERRO: ..." se inválida)
    A-->>CS: "Anotei sua despesa de R$ 35,90 com almoço."
    CS-->>API: {transcricao, resposta}
    API-->>U: 200 JSON (o navegador fala a resposta)
```

Quando uma regra de negócio é violada, a ferramenta não lança exceção para o modelo: devolve `ERRO: ...` como texto, e a IA explica o problema à pessoa em vez de gravar.

## 🏛️ Arquitetura

Arquitetura **hexagonal (portas e adaptadores)**. As dependências apontam sempre para dentro; `domain` e `application` são Java puro.

```mermaid
flowchart LR
    subgraph IN["adapter.in"]
        WEB["OrcamentoController<br/>REST + validação"]
    end

    subgraph CORE["núcleo (Java puro)"]
        direction TB
        subgraph APP["application"]
            PIN["portas de entrada<br/>RegistrarTransacao<br/>ConsultarOrcamento<br/>ProcessarComando"]
            SVC["OrcamentoService<br/>ComandoService"]
            POUT["portas de saída<br/>Transacoes · Transcritor<br/>Assistente · Sintetizador"]
        end
        DOM["domain<br/>Transacao · TipoTransacao<br/>regras de negócio"]
    end

    subgraph OUT["adapter.out"]
        PERS["persistence<br/>JPA + PostgreSQL"]
        AI["ai (Spring AI)<br/>ChatClient · Transcrição<br/>+ FerramentasOrcamento"]
    end

    CFG["config<br/>DealFlowConfig<br/>(monta os beans)"]

    WEB --> PIN
    PIN -.implementada por.-> SVC
    SVC --> DOM
    SVC --> POUT
    PERS -.implementa.-> POUT
    AI -.implementa.-> POUT
    AI -- "Tool Calling" --> PIN
    CFG -. liga .-> SVC
    CFG -. liga .-> PERS
    CFG -. liga .-> AI
```

| Pacote (`br.com.dealflow`) | Responsabilidade | Pode usar Spring/JPA? |
|---|---|---|
| `domain` | Entidade `Transacao`, tipos e regras de negócio | ❌ |
| `application` | Casos de uso e portas (entrada e saída) | ❌ |
| `adapter.in.web` | Controller REST, DTOs, Bean Validation, tradução de erros em HTTP | ✅ |
| `adapter.out.persistence` | Entidade JPA, repositório Spring Data, mapeamento para o domínio | ✅ |
| `adapter.out.ai` | `ChatClient`, transcrição, voz opcional e as ferramentas do Tool Calling | ✅ |
| `config` | Montagem dos beans (único lugar que conhece adapters e casos de uso) | ✅ |

**Decisões de projeto**

- A IA é uma **porta de saída**: o provedor é um detalhe de infraestrutura. Trocar de provedor (ou usar *fakes* nos testes) não toca no núcleo.
- Dinheiro é `BigDecimal` com escala 2; nunca `double`/`float`.
- As ferramentas da IA só **traduzem parâmetros e delegam** aos casos de uso: nenhuma regra de negócio vive no código da IA.
- `ArquiteturaTest` garante as regras acima a cada build (imports proibidos, `double`/`float`, lista de dependências).

## 🗂️ Estrutura do projeto

```text
DealFlow-AI/
├── infra/docker-compose.yml          # PostgreSQL 16 para desenvolvimento
├── pom.xml                           # Spring Boot 4.1.1 + BOM do Spring AI 2.0.1
├── scripts/hooks/pre-commit          # bloqueia commit com chave de API
├── src/main/java/br/com/dealflow/
│   ├── DealFlowApplication.java
│   ├── domain/                       # Transacao, TipoTransacao, TransacaoInvalidaException
│   ├── application/
│   │   ├── OrcamentoService.java     # registrar, listar, resumir
│   │   ├── ComandoService.java       # áudio → texto → IA → resposta
│   │   └── port/{in,out}/            # contratos do núcleo
│   ├── adapter/
│   │   ├── in/web/                   # OrcamentoController, OrcamentoExceptionHandler
│   │   └── out/
│   │       ├── persistence/          # TransacaoJpaEntity, repositório, adapter
│   │       └── ai/                   # SpringAiAssistente, Transcritor, Sintetizador, FerramentasOrcamento
│   └── config/DealFlowConfig.java
├── src/main/resources/
│   ├── application.yml               # provedor, modelos e banco
│   └── static/index.html             # página: grava o microfone e fala a resposta
└── src/test/java/br/com/dealflow/    # domain, application, adapter, ArquiteturaTest, DealFlowIT
```

## 🧰 Tecnologias

| Camada | Tecnologia | Uso |
|---|---|---|
| Linguagem | Java 21 | `record`s, API moderna |
| Framework | Spring Boot 4.1.1 | `webmvc`, `validation`, `data-jpa` |
| IA | Spring AI 2.0.1 | `ChatClient`, `@Tool`, `TranscriptionModel` |
| Provedor de IA | [Groq](https://console.groq.com) (plano gratuito) | chat `qwen/qwen3.8-27b`; transcrição `whisper-large-v3-turbo` |
| Voz | Web Speech API (navegador) | resposta falada em `pt-BR`, sem custo |
| Persistência | Spring Data JPA + PostgreSQL 16 | tabela `transacao_orcamento` |
| Build | Maven Wrapper | sem instalação prévia do Maven |
| Infra | Docker Compose | banco local |
| Testes | JUnit 5, AssertJ, MockMvc | unitários sem banco e sem provedor de IA |

> O starter do Spring AI se chama `spring-ai-starter-model-openai` porque implementa o **protocolo da OpenAI**, que o Groq também fala. Por isso as propriedades começam com `spring.ai.openai.*`, mas **nenhuma conta da OpenAI é usada**.

## ✨ Melhoria implementada

**Validações antes de salvar** (regras no domínio, `Transacao.nova`) e **novas consultas financeiras** (por categoria, por período e resumo).

| Regra | Resultado se violada |
|---|---|
| valor maior que zero (normalizado para 2 casas) | HTTP 422 / `ERRO:` para a IA |
| descrição e tipo obrigatórios | HTTP 422 / `ERRO:` |
| data não pode estar no futuro (sem data = hoje) | HTTP 422 / `ERRO:` |
| categoria vazia | vira `outros` |

Novas ferramentas para a IA: `registrarTransacao`, `listarTransacoes` (filtros por categoria e período) e `consultarSaldo` (receitas, despesas, saldo e despesas por categoria).

## 🚀 Como executar

**Pré-requisitos:** Java 21, Docker e uma chave **gratuita** do Groq (sem cartão): crie em [console.groq.com/keys](https://console.groq.com/keys).

```powershell
# 1. Banco (porta local 5436; troque com DEALFLOW_DB_PORT e ajuste DB_URL)
docker compose -f infra/docker-compose.yml up -d postgres

# 2. Chave do Groq: só por variável de ambiente, nunca em arquivo
$env:GROQ_API_KEY = "gsk_..."

# 3. Subir a aplicação (porta 8080)
.\mvnw.cmd spring-boot:run
```

Em Linux/macOS use `./mvnw` e `export GROQ_API_KEY=...`. Depois abra **http://localhost:8080/**.

| Variável | Padrão | Para quê |
|---|---|---|
| `GROQ_API_KEY` | `sem-chave` | Chave do Groq. Sem ela a app sobe, mas os endpoints de comando respondem 500 |
| `DB_URL` | `jdbc:postgresql://localhost:5436/dealflow` | Banco |
| `DB_USER` / `DB_PASSWORD` | `dealflow` / `dealflow` | Credenciais do banco local |

Modelos e provedor ficam em `src/main/resources/application.yml` (`spring.ai.openai.*`). Para usar outro provedor compatível, troque `base-url`, a chave e os nomes dos modelos; o código não muda.

**Limitações do plano gratuito:** há limite de requisições e de tokens de saída por minuto (por isso `max-completion-tokens: 500` no `application.yml`; se vier erro 429, espere cerca de 1 minuto). Modelos de raciocínio como `openai/gpt-oss-*` não funcionam neste projeto (devolvem `reasoning_content`, que o Spring AI reenvia e o Groq recusa); por isso o chat usa o Qwen. A voz do servidor está desligada (veja abaixo).

## 🗣️ Voz gratuita no navegador

A página **http://localhost:8080/** tem o botão 🎙️: clique, fale e clique de novo para enviar (gravações com menos de 0,8 s são descartadas com um aviso). O navegador grava o áudio (`MediaRecorder`), envia para `/orcamento/comandos/audio` e **fala a resposta** com a voz `pt-BR` do próprio navegador (Web Speech API). Também há campo de texto e o saldo atualizado em tempo real.

- O Groq não tem voz (TTS) em português, então a **voz do servidor fica desligada** (`dealflow.voz.servidor: false`) e `/comandos/audio/voz` responde **501** com uma mensagem clara.
- Para ligar a voz do servidor com outro provedor TTS compatível, defina `dealflow.voz.servidor: true` e configure `spring.ai.openai.audio.speech.*`.
- O microfone exige `localhost` ou HTTPS. A qualidade da voz depende das vozes instaladas no sistema/navegador.

## 🔐 Segurança das chaves

- A chave só existe como **variável de ambiente** (`GROQ_API_KEY`); nenhum arquivo versionado tem chave real.
- `.gitignore` bloqueia `.env*`, `application-local*.yml`, `*.key` e `secrets*`. Para guardar a chave localmente, use um desses arquivos.
- **Hook de pré-commit** (`scripts/hooks/pre-commit`) recusa commits com padrões de chave (`sk-`, `gsk_`, `ghp_`, `AKIA...`). Ative uma vez por clone:

```powershell
git config core.hooksPath scripts/hooks
```

- No GitHub, ative também *Settings → Code security → Secret scanning* e *Push protection* (grátis em repositórios públicos) para bloquear no servidor.
- Se uma chave vazar (chat, print, commit), **revogue-a** no painel do provedor e crie outra.

## 🔌 Endpoints

Base: `/orcamento`

| Método | Rota | Descrição |
|---|---|---|
| `POST` | `/comandos/audio` | **Fluxo principal.** Multipart, campo `arquivo` (wav, mp3, m4a, webm...). Retorna `{transcricao, resposta}` |
| `POST` | `/comandos/texto` | `{"texto": "..."}`: mesmo fluxo sem transcrição, para testar sem microfone |
| `POST` | `/comandos/audio/voz` | Resposta falada pelo servidor (`audio/mpeg`). **501** enquanto a voz do servidor estiver desligada |
| `POST` | `/transacoes` | Cria transação (201; 422 se inválida; 400 se faltar campo) |
| `GET` | `/transacoes?categoria=&de=&ate=` | Lista transações (datas `AAAA-MM-DD`) |
| `GET` | `/resumo?de=&ate=` | Receitas, despesas, saldo e despesas por categoria |

## 🧪 Como testar o fluxo principal

```powershell
# Texto (mais simples)
curl.exe -X POST localhost:8080/orcamento/comandos/texto `
  -H "Content-Type: application/json" `
  -d '{\"texto\":\"gastei 35 reais e 90 no almoco hoje\"}'

# Áudio
curl.exe -X POST localhost:8080/orcamento/comandos/audio -F "arquivo=@comando.wav"

# Conferir o que foi gravado
curl.exe localhost:8080/orcamento/resumo
```

Falas para experimentar: *"recebi 3000 de salário"*, *"quanto gastei com alimentação este mês?"*, *"qual meu saldo?"*, *"gastei zero no mercado"* (a IA explica a recusa).

### Execução real (Groq)

```text
> gastei 12 reais no uber hoje
Pronto, registrei 12 reais no Uber, categoria transporte.

> qual meu saldo?
Seu saldo está em -R$ 60,40: você tem receitas de R$ 0,00 e despesas de R$ 60,40 (alimentação R$ 35,90, transporte R$ 12,00 e outra R$ 12,50).

> gastei zero reais no mercado
O sistema não aceita valor zero — precisa ser maior que zero para registrar. (...)
```

Áudio (WAV gerado com a voz do Windows dizendo *"Gastei quarenta e cinco reais no supermercado hoje"*):

```json
{
  "transcricao": "Gastei 45 reais no supermercado hoje",
  "resposta": "Pronto! Registrei sua despesa de R$ 45,00 no supermercado hoje (alimentação)."
}
```

Isso confirma o fluxo completo: **áudio → transcrição → LLM → Tool Calling → domínio → PostgreSQL → resposta**, incluindo a recusa de uma regra de negócio explicada pela IA.

## ✅ Testes

| Comando | O que roda | Precisa de |
|---|---|---|
| `.\mvnw.cmd test` | Domínio, casos de uso, ferramentas do Tool Calling, contrato HTTP e regras de arquitetura | nada (sem banco, sem provedor de IA) |
| `.\mvnw.cmd test "-Dtest=*IT"` | Contexto completo + gravação real no PostgreSQL | Postgres no ar |

A IA e a persistência são trocadas por *fakes* nos testes unitários, então eles são rápidos, gratuitos e determinísticos.

> **Status da verificação:** o fluxo completo (texto e áudio → transcrição → IA → banco) foi exercitado de ponta a ponta no Groq. A página de voz foi servida e seus endpoints verificados, mas a **gravação pelo microfone no navegador deve ser testada manualmente**. A voz do servidor está desligada e não foi testada.

## 🧠 O que aprendi

**Trocar a OpenAI pelo Groq sem mexer no núcleo.** A chave da OpenAI exige conta de API com saldo, separada da assinatura do ChatGPT, e sem crédito as chamadas falham mesmo com a chave válida. Para o projeto ser gratuito de rodar, substituí a OpenAI pelo Groq, que tem camada gratuita e é compatível com a API da OpenAI no Spring AI. A troca foi só de configuração (URL base, chave e nomes dos modelos), e `domain` e `application` não mudaram uma linha. Foi a prova mais concreta de que colocar a IA atrás de uma porta valeu a pena: o provedor virou um detalhe de infraestrutura.

**Voz gratuita pelo navegador.** Para a resposta falada não depender de serviço pago, usei a Web Speech API do navegador, tanto para ouvir quanto para falar. O trade-off é que a qualidade depende do navegador e das vozes instaladas.

**Segredos.** A chave do Groq entra só por variável de ambiente, protegida por `.gitignore`, hook de pré-commit e secret scanning do GitHub.

**Tool Calling na prática.** A IA não executa nada sozinha: ela *pede* a chamada de um método que eu escrevo, e as regras de negócio continuam no meu domínio. Quando uma regra é violada, devolver o erro como texto (`ERRO: ...`) em vez de lançar exceção deixa a própria IA explicar a recusa à pessoa, sem gravar nada indevido.

**Nem todo modelo serve.** Modelos de raciocínio (`gpt-oss`) quebraram o Tool Calling no Groq porque o Spring AI reenvia o campo `reasoning_content`, e o provedor recusa. Só descobri isso rodando de verdade, o que mostra que testar com *fakes* garante o meu código, mas não substitui um teste real com o provedor. Também aprendi que o formato do áudio é deduzido pela extensão do arquivo, por isso o nome original é repassado à transcrição.

## 🗺️ Próximos passos

- Filtrar no banco em vez de em memória (`OrcamentoService.listar`) quando o volume crescer.
- Memória de conversa (`ChatMemory`) para comandos de acompanhamento ("e no mês passado?").
- Autenticação e transações por usuário.
