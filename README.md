# EloADV — Verificação de contatos na advocacia

O **EloADV** é uma iniciativa independente, com proposta de uso gratuito, para **clientes, advogados, advogadas e escritórios de advocacia no Brasil**. Ajuda a verificar o número que entrou em contato sobre um processo, um alvará ou um pedido de transferência, situações exploradas no **golpe do falso advogado**. [Campanha da Ordem dos Advogados do Brasil](https://www.oab.org.br/noticia/63063/oab-lanca-campanha-nacional-e-plataforma-de-verificacao-contra-golpe-do-falso-advogado)

O cliente usa **Check** para consultar um número com a inscrição do profissional na **OAB** e a respectiva UF. Com um vínculo ativo, pode pedir uma confirmação específica por **Auth**. A jornada do cliente foi desenhada para o **WhatsApp**. O advogado administra seus canais e responde aos pedidos no **aplicativo Android**.

![Painel real do EloADV para Android com canais autorizados, clientes vinculados e uma solicitação de autenticação pendente](docs/images/eloadv-capa.webp)

[Check no WhatsApp](#check-no-whatsapp) · [Aplicativo do advogado](#aplicativo-do-advogado) · [Pareamento](#pareamento-para-auth) · [Auth](#auth-para-confirmar-uma-conversa) · [OAB, Telegram e Stellar](#oab-whatsapp-telegram-e-stellar)

[Painel do aplicativo em tema escuro](docs/images/android/painel-escuro.webp)

## Check no WhatsApp

Recebeu uma mensagem de um número novo dizendo que há uma novidade no seu processo? **Check** consulta a lista de canais autorizados para a inscrição profissional informada. Qualquer pessoa pode fazer a consulta, inclusive enquanto o advogado está offline.

1. Na conversa do EloADV, escolha **Verificar um contato**.
2. Informe a inscrição do advogado na **OAB**, a **UF** de registro e o **número que entrou em contato**.
3. Leia a situação daquele número antes de responder ou compartilhar dados.

![Exemplo de consulta Check no WhatsApp e os três resultados possíveis](docs/images/eloadv-check-whatsapp.webp)

*Exemplo ilustrado de conversa do EloADV. A integração com o WhatsApp Business está prevista.* [Telas oficiais do menu interativo](https://developers.facebook.com/documentation/business-messaging/whatsapp/messages/interactive-list-messages) · [Captura de uma conversa comercial publicada pela Meta](https://about.fb.com/br/wp-content/uploads/sites/11/2024/06/PortugueseBR_WhatsApp_Conversation_Meta-Verified.png?resize=960%2C541&w=960)

| Resposta | Como interpretar |
| --- | --- |
| **Canal autorizado** | O número consta no registro vigente para a OAB/UF consultada. |
| **Canal não confirmado** | O registro não confirmou uma autorização para esse número. Fale com o advogado por um contato que você já conhece ou solicite Auth se houver um vínculo ativo. |
| **Não foi possível verificar** | A consulta estava indisponível ou os dados precisam ser revisados. Confira o número, a OAB e a UF antes de tentar novamente. |

O resultado do Check descreve o registro do número. Para confirmar o conteúdo de uma mensagem ou um pedido de transferência, converse com o advogado por um contato conhecido. [Orientações da OAB sobre o golpe do falso advogado](https://www.oab.org.br/noticia/63063/oab-lanca-campanha-nacional-e-plataforma-de-verificacao-contra-golpe-do-falso-advogado)

<details>

<summary>Ver a consulta em movimento</summary>

![Animação ilustrada do Check. O cliente escolhe verificar um contato, informa a OAB, a UF e o número e recebe a situação do canal](docs/images/eloadv-check.gif)

</details>

## Aplicativo do advogado

1. **Cadastre-se no app** com CPF, OAB/UF, WhatsApp e senha. A confirmação do número é uma etapa do cadastro. A identidade profissional depende de verificação independente.
2. Em **Meus canais**, adicione os números usados no atendimento, como o WhatsApp pessoal e o do escritório. Confirme o controle de cada número e autorize o canal que deverá aparecer como autorizado no Check.
3. Em caso de perda ou comprometimento, **suspenda um canal** ou acione o **Modo emergência** para suspender todos. Consultas futuras passam a refletir a suspensão, que também revoga as confirmações vinculadas aos canais atingidos.

![Capturas reais do Android mostrando o cadastro profissional, a lista de canais autorizados e o estado após a suspensão](docs/images/eloadv-canais.webp)

[Cadastro](docs/images/android/cadastro-claro.webp) · [Validação de identidade](docs/images/android/validacao-pendente-claro.webp) · [Canais autorizados](docs/images/android/canais-claro.webp) · [Canais suspensos](docs/images/android/canais-suspensos-claro.webp)

## Pareamento para Auth

O vínculo permite que o cliente peça a confirmação de uma conversa diretamente ao advogado que o atende.

1. No app, o advogado abre **Clientes → Vincular cliente**, informa um apelido privado e gera um **convite por QR de uso único**, válido por dez minutos.
2. O cliente aceita o convite pelo **WhatsApp**. O advogado confere quem aceitou e aprova o vínculo no app.
3. Com o vínculo ativo, o cliente passa a poder escolher **Solicitar autenticação**. O advogado pode suspender o vínculo em **Meus clientes**.

![Capturas reais do Android mostrando o QR de uso único e a lista privada de clientes com vínculos ativos](docs/images/eloadv-pareamento.webp)

[Convite por QR](docs/images/android/pareamento-claro.webp) · [Lista de clientes](docs/images/android/clientes-claro.webp)

## Auth para confirmar uma conversa

Use **Auth** quando for importante confirmar que o advogado reconhece uma comunicação com você, inclusive se o número for novo. O pedido fica vinculado ao cliente e ao número consultado, com prazo de cinco minutos.

| Cliente no WhatsApp | Advogado no app |
| --- | --- |
| Solicita Auth para o número que entrou em contato. | Abre o pedido com o apelido do cliente, o número e o prazo. |
| Aguarda a decisão. | Comprova a origem pelo canal solicitado e autoriza ou recusa a comunicação. |
| Recebe o resultado. Se confirmado, vê o número consultado, a plataforma, o horário da aprovação e a validade. | Pode consultar o estado da solicitação no histórico. |

![Duas capturas reais do Android mostrando o pedido e a aprovação. Ao lado, uma resposta ilustrada no WhatsApp com número, horário e validade](docs/images/eloadv-auth.webp)

[Solicitação recebida](docs/images/android/auth-temporario-claro.webp) · [Aprovação do advogado](docs/images/android/aprovacao-auth-claro.webp) · [Confirmação e validade](docs/images/android/auth-confirmado-escuro.webp)

O pedido aceita uma decisão. Se o prazo terminar, fica **expirado**. Se a origem observada divergir, o resultado é **inconclusivo** e o outro número permanece privado. Um número fora do registro pode ser confirmado para aquele pedido. Para aparecer no Check, ele precisa passar pelo fluxo de autorização de canais.

<details>

<summary>Ver a confirmação no app em movimento</summary>

![Animação com capturas reais do Android. O advogado revisa a solicitação de um número fora do registro, aprova a origem correspondente e confere o resultado e a validade](docs/images/eloadv-auth.gif)

</details>

## Privacidade e controle

- **Consulta mínima.** A resposta pública do Check contém apenas a situação do número consultado. Para consultar, o cliente informa a OAB/UF e o número.
- **Identidade e canal são verificações distintas.** O profissional precisa comprovar quem é e o controle dos canais que deseja autorizar.
- **Confirmação limitada ao pedido.** O Auth depende de um vínculo vigente, do número observado e da decisão do advogado. A suspensão do vínculo bloqueia novas solicitações e invalida as confirmações ligadas a ele.

## OAB, WhatsApp, Telegram e Stellar

**Ordem dos Advogados do Brasil (OAB).** O Check usa a inscrição profissional e a UF para consultar os canais que o advogado autorizou no EloADV. Os serviços oficiais da OAB permitem conferir a inscrição e a identidade profissional. [Cadastro Nacional dos Advogados](https://consulta.oab.org.br/) · [ConfirmADV](https://confirmadv.oab.org.br/)

<img src="docs/images/marcas/whatsapp.png" width="34" alt=""> **WhatsApp Business.** Canal principal previsto para o cliente consultar um número, aceitar convites, solicitar Auth e receber o resultado. [Central de marca do WhatsApp](https://www.meta.com/brand/resources/whatsapp/whatsapp-brand/)

<img src="docs/images/marcas/telegram.png" width="23" alt=""> **Telegram.** Canal adicional em avaliação para os fluxos de consulta e confirmação. [Marca oficial do Telegram](https://telegram.org/tour/screenshots)

**Stellar e Soroban.** A verificação de provas de conhecimento zero (ZK) do Check está planejada para a Stellar Testnet, em um contrato Soroban. [Documentação do Soroban](https://developers.stellar.org/docs/build/smart-contracts/overview)

A proposta para a **Stellar** é permitir a verificação de que um canal consta ou está ausente do registro autorizado, com uma prova vinculada à versão vigente desse registro. O desenho mantém a lista de contatos, os telefones e os documentos pessoais fora da rede. O **Auth** continua sendo a confirmação de uma conversa específica pelo advogado.

## Código e evidências

| Componente | O que contém |
| --- | --- |
| [Telas do aplicativo Android](docs/images/android/) | Capturas de uma interface nativa em Kotlin, Jetpack Compose e Material 3, renderizadas no emulador com dados fictícios. |
| [Núcleo Rust](crates/core/) | Regras do registro, uso único dos convites, pareamento e decisão Auth. |
| [API HTTP](docs/API.md) e [interface web](apps/web/) | Consulta Check e fluxos dos perfis de cliente e advogado. |
| [Testes das regras](crates/core/tests/scenario.rs) e [testes HTTP](crates/api/tests/demo.rs) | Cobertura de suspensão, expiração, revogação do vínculo e origem divergente. |
| [Marca do EloADV](docs/images/eloadv-marca.svg) | Escudo e elos do aplicativo em um único vetor. |
