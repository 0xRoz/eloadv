# EloADV

O EloADV é uma ferramenta em desenvolvimento para ajudar a prevenir o golpe do falso advogado. A primeira versão é uma demonstração web de verificação de canais de comunicação entre advogados e clientes.

## Como funciona

- **Check** consulta um número e uma OAB/UF no registro vigente. A resposta informa se o canal consta como autorizado, se continua sem confirmação ou se a consulta não pôde ser concluída.
- **Pareamento** vincula o cliente ao advogado. O advogado gera um convite de uso único, o cliente aceita o código e o advogado aprova o vínculo.
- **Auth** permite ao cliente pareado solicitar uma confirmação sobre um canal específico. O advogado pode confirmar ou recusar o pedido. A resposta mostra os detalhes da confirmação quando o canal consultado coincide com o canal observado e a autorização continua válida.
- **Gestão de canais** permite cadastrar, autorizar e suspender canais. A suspensão afeta as consultas seguintes e invalida as confirmações associadas ao canal.

## Demonstração web

O navegador alterna entre os papéis de advogado e cliente no mesmo cenário. A demonstração usa OABs e números fictícios e simula o controle do canal e a origem das mensagens. Cada cenário fica em memória e volta ao estado inicial quando o serviço reinicia.

Com Rust e Cargo 1.100 ou superior, a demonstração pode ser executada localmente.

```sh
cargo run --locked -p eloadv-api
```

O serviço responde em [http://127.0.0.1:8080](http://127.0.0.1:8080). O cenário inicial tem um canal de exemplo, `+55 (00) 00000-0001`, associado à inscrição fictícia `DEMO-1001 / SP`.

## Arquitetura

- `crates/core/` implementa as regras de Check, pareamento e Auth.
- `crates/api/` expõe a API HTTP com Axum e gerencia as sessões de demonstração.
- `apps/web/` contém a interface responsiva em HTML, CSS e JavaScript de navegador. Os recursos web são incorporados ao binário Rust.

A próxima etapa inclui um cliente Android nativo em Kotlin e Jetpack Compose. A verificação institucional e a integração real com WhatsApp são etapas futuras. [Referência da API](docs/API.md)

## Validação

```sh
cargo fmt --all --check
cargo test --workspace --locked
cargo clippy --workspace --all-targets --locked -- -D warnings
```
