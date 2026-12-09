<div align="center">

# 🎙️ DealFlow AI

**Orçamento pessoal por voz: fale, a IA entende, executa e responde.**

API REST inteligente com Spring Boot e Spring AI que transforma comandos de voz em transações financeiras reais.

![Java](https://img.shields.io/badge/Java-21-ED8B00?logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.1.1-6DB33F?logo=springboot&logoColor=white)
![Spring AI](https://img.shields.io/badge/Spring%20AI-2.0.1-6DB33F?logo=spring&logoColor=white)
![OpenAI](https://img.shields.io/badge/OpenAI-chat%20%7C%20whisper%20%7C%20tts-412991?logo=openai&logoColor=white)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-16-4169E1?logo=postgresql&logoColor=white)
![Maven](https://img.shields.io/badge/Maven-wrapper-C71A36?logo=apachemaven&logoColor=white)
![Docker](https://img.shields.io/badge/Docker-compose-2496ED?logo=docker&logoColor=white)
![Arquitetura](https://img.shields.io/badge/arquitetura-hexagonal-blueviolet)
![Testes](https://img.shields.io/badge/testes-22%20unit%C3%A1rios%20%2B%201%20integra%C3%A7%C3%A3o-brightgreen)

[Visão geral](#-visão-geral) · [Fluxo](#-fluxo-principal) · [Arquitetura](#-arquitetura) · [Executar](#-como-executar) · [API](#-endpoints) · [Testes](#-testes) · [Aprendizados](#-o-que-aprendi)

</div>

---

## 📌 Visão geral

A pessoa grava um áudio como *"gastei 35 reais e 90 no almoço hoje"*. A aplicação:

1. **transcreve** o áudio em texto (OpenAI `whisper-1`);
2. usa um **LLM** (`ChatClient`) para entender a intenção;
3. o modelo chama **funções reais** da aplicação via **Tool Calling** (registrar, listar, consultar saldo);
4. as **regras de negócio** do domínio validam e gravam no PostgreSQL;
5. gera a **resposta final** em texto e, se quiser, em **voz** (OpenAI `tts-1`).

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
    participant S as Sintetizador (TTS)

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
    API-->>U: 200 JSON
    opt endpoint /audio/voz
        API->>S: sintetizar(resposta)
        S-->>U: audio/mpeg
    end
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
        AI["ai<br/>ChatClient · Whisper · TTS<br/>+ FerramentasOrcamento"]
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
| `adapter.out.ai` | `ChatClient`, transcrição, voz e as ferramentas do Tool Calling | ✅ |
| `config` | Montagem dos beans (único lugar que conhece adapters e casos de uso) | ✅ |

**Decisões de projeto**

- A IA é uma **porta de saída**: trocar de provedor ou usar *fakes* nos testes não toca no núcleo.
- Dinheiro é `BigDecimal` com escala 2; nunca `double`/`float`.
- As ferramentas da IA só **traduzem parâmetros e delegam** aos casos de uso: nenhuma regra de negócio vive no código da IA.
- `ArquiteturaTest` garante as regras acima a cada build (imports proibidos, `double`/`float`, lista de dependências).

## 🗂️ Estrutura do projeto

```text
DealFlow-AI/
├── infra/docker-compose.yml          # PostgreSQL 16 para desenvolvimento
├── pom.xml                           # Spring Boot 4.1.1 + BOM do Spring AI 2.0.1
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
│   │       └── ai/                   # OpenAiAssistente, Transcritor, Sintetizador, FerramentasOrcamento
│   └── config/DealFlowConfig.java
├── src/main/resources/
│   ├── application.yml, application-groq.yml
│   └── static/index.html             # página: grava o microfone e fala a resposta (grátis)
├── scripts/hooks/pre-commit          # bloqueia commit com chave de API
└── src/test/java/br/com/dealflow/    # domain, application, adapter, ArquiteturaTest, DealFlowIT
```

## 🧰 Tecnologias

| Camada | Tecnologia | Uso |
|---|---|---|
| Linguagem | Java 21 | `record`s, `switch`, API moderna |
| Framework | Spring Boot 4.1.1 | `webmvc`, `validation`, `data-jpa` |
| IA | Spring AI 2.0.1 | `ChatClient`, `@Tool`, `TranscriptionModel`, `TextToSpeechModel` |
| Modelos | OpenAI | `gpt-4o-mini` (chat), `whisper-1` (áudio→texto), `tts-1` (texto→voz) |
| Persistência | Spring Data JPA + PostgreSQL 16 | tabela `transacao_orcamento` |
| Build | Maven Wrapper | sem instalação prévia do Maven |
| Infra | Docker Compose | banco local |
| Testes | JUnit 5, AssertJ, MockMvc | unitários sem banco e sem OpenAI |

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

**Pré-requisitos:** Java 21, Docker e uma chave da OpenAI com crédito.

```powershell
# 1. Banco (porta local 5436; troque com DEALFLOW_DB_PORT e ajuste DB_URL)
docker compose -f infra/docker-compose.yml up -d postgres

# 2. Chave da OpenAI: só por variável de ambiente, nunca em arquivo
$env:OPENAI_API_KEY = "sk-..."

# 3. Subir a aplicação (porta 8080)
.\mvnw.cmd spring-boot:run
```

Em Linux/macOS use `./mvnw` e `export OPENAI_API_KEY=...`.

| Variável | Padrão | Para quê |
|---|---|---|
| `OPENAI_API_KEY` | `sem-chave` | Chave da OpenAI. Sem ela a app sobe, mas os endpoints de comando respondem 500 |
| `DB_URL` | `jdbc:postgresql://localhost:5436/dealflow` | Banco |
| `DB_USER` / `DB_PASSWORD` | `dealflow` / `dealflow` | Credenciais do banco local |

Modelos e voz ficam em `src/main/resources/application.yml` (`spring.ai.openai.*`).

## 🔌 Endpoints

Base: `/orcamento`

| Método | Rota | Descrição |
|---|---|---|
| `POST` | `/comandos/audio` | **Fluxo principal.** Multipart, campo `arquivo` (mp3, wav, m4a...). Retorna `{transcricao, resposta}` |
| `POST` | `/comandos/audio/voz` | Igual, mas devolve a resposta falada (`audio/mpeg`, voz da OpenAI; 501 se desligada); transcrição no cabeçalho `X-Transcricao` (URL-encoded) |
| `POST` | `/comandos/texto` | `{"texto": "..."}`: mesmo fluxo sem transcrição, para testar sem microfone |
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
curl.exe -X POST localhost:8080/orcamento/comandos/audio -F "arquivo=@comando.mp3"

# Resposta falada
curl.exe -X POST localhost:8080/orcamento/comandos/audio/voz -F "arquivo=@comando.mp3" -o resposta.mp3

# Conferir o que foi gravado
curl.exe localhost:8080/orcamento/resumo
```

Falas para experimentar: *"recebi 3000 de salário"*, *"quanto gastei com alimentação este mês?"*, *"qual meu saldo?"*, *"gastei zero no mercado"* (a IA explica a recusa).

Exemplo de transação criada diretamente pela API REST:

```json
{
  "id": "4b3cb556-5533-45b9-bded-8ba02bd02fb7",
  "tipo": "DESPESA",
  "descricao": "almoco",
  "categoria": "alimentacao",
  "valor": 35.90,
  "data": "2026-12-09"
}
```

## 🆓 Testar sem pagar (perfil Groq)

O Spring AI fala com qualquer API compatível com OpenAI, então dá para trocar só a configuração. O perfil `groq` usa o plano gratuito do [Groq](https://console.groq.com) (sem cartão): chat com `qwen/qwen3.8-27b` e transcrição com `whisper-large-v3-turbo`.

```powershell
$env:GROQ_API_KEY = "gsk_..."
$env:SPRING_PROFILES_ACTIVE = "groq"
.\mvnw.cmd spring-boot:run
```

Limitações deste perfil: o plano gratuito tem limite de requisições por minuto; o modelo `openai/gpt-oss-*` não funciona (ele devolve `reasoning_content`, que o Spring AI reenvia e o Groq recusa); e a **voz do servidor** (`/comandos/audio/voz`) fica desligada (501), pois o Groq não tem `tts-1` e seu modelo de voz só fala inglês. Para voz grátis em português, veja a seção abaixo.

### Execução real (perfil Groq)

Comandos de texto:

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

## 🗣️ Voz grátis, sem OpenAI (no navegador)

A aplicação serve uma página em **http://localhost:8080/**: segure o botão 🎙️ e fale. O navegador grava o áudio, envia para `/orcamento/comandos/audio` (transcrição + IA + domínio) e **fala a resposta** com a voz `pt-BR` do próprio navegador (Web Speech API), sem custo e sem chave. Também há um campo de texto e o saldo atualizado em tempo real.

- No perfil `groq` a voz do servidor fica desligada (`dealflow.voz.servidor: false`) e `/comandos/audio/voz` responde **501** com uma mensagem clara.
- No perfil padrão (OpenAI) a voz do servidor continua disponível em `/comandos/audio/voz`.
- O microfone exige `localhost` ou HTTPS. A qualidade da voz depende das vozes instaladas no sistema.

## 🔐 Segurança das chaves

- As chaves só existem como **variáveis de ambiente** (`OPENAI_API_KEY`, `GROQ_API_KEY`); nenhum arquivo versionado tem chave real.
- `.gitignore` bloqueia `.env*`, `application-local*.yml`, `*.key` e `secrets*`. Para guardar chaves localmente, use um desses arquivos.
- **Hook de pré-commit** (`scripts/hooks/pre-commit`) recusa commits com padrões de chave (`sk-`, `gsk_`, `ghp_`, `AKIA...`). Ative uma vez por clone:

```powershell
git config core.hooksPath scripts/hooks
```

- No GitHub, ative também *Settings → Code security → Secret scanning* e *Push protection* (grátis em repositórios públicos) para bloquear no servidor.
- Se uma chave vazar (chat, print, commit), **revogue-a** no painel do provedor e crie outra.

## ✅ Testes

| Comando | O que roda | Precisa de |
|---|---|---|
| `.\mvnw.cmd test` | Domínio, casos de uso, ferramentas do Tool Calling, contrato HTTP e regras de arquitetura | nada (sem banco, sem OpenAI) |
| `.\mvnw.cmd test "-Dtest=*IT"` | Contexto completo + gravação real no PostgreSQL | Postgres no ar |

A IA e a persistência são trocadas por *fakes* nos testes unitários, então eles são rápidos, gratuitos e determinísticos.

> **Status da verificação:** o fluxo de IA foi exercitado de ponta a ponta com o perfil Groq (veja acima). A voz do servidor (`tts-1`) depende de uma conta OpenAI com crédito e não foi testada; a página de voz no navegador foi servida e os endpoints verificados, mas a gravação pelo microfone deve ser testada manualmente.

## 🧠 O que aprendi

*(Escreva com as suas palavras.)* Pontos que o projeto ilustra:

- **Tool Calling:** a IA não executa nada sozinha; ela *pede* a chamada de um método que eu escrevo, e as regras de negócio continuam no meu domínio.
- **IA atrás de portas:** deixa o fluxo testável sem rede nem custo e permite trocar de provedor.
- **Erro como texto:** devolver a falha da ferramenta como texto permite à IA se corrigir e explicar a recusa.
- **Detalhe da transcrição:** a OpenAI deduz o formato pela extensão do arquivo, por isso o nome original é repassado.

## 🗺️ Próximos passos

- Filtrar no banco em vez de em memória (`OrcamentoService.listar`) quando o volume crescer.
- Memória de conversa (`ChatMemory`) para comandos de acompanhamento ("e no mês passado?").
- Autenticação e transações por usuário.
