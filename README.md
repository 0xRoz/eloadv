# EloADV — Confira o contato do seu advogado

Recebeu uma mensagem no WhatsApp sobre seu processo? Confira o número antes de responder, enviar dados ou pagar. O EloADV ajuda a evitar o **golpe do falso advogado**. É um projeto independente, com proposta de uso gratuito, para clientes, advogados e escritórios no Brasil. [Orientações da OAB](https://www.oab.org.br/noticia/63063/oab-lanca-campanha-nacional-e-plataforma-de-verificacao-contra-golpe-do-falso-advogado)

![App EloADV com os números de atendimento e os pedidos do advogado](docs/images/eloadv-capa.webp)

**[Abrir o EloADV](https://eloadv.midnorth.com.br/)** · [Conferir número](#conferir-número) · [Confirmar conversa](#confirmar-conversa) · [Para advogados](#para-advogados) · [Provas na Stellar](#provas-na-stellar)

## Conferir número

Use **Conferir número** para saber se o advogado autorizou um telefone para atendimento.

1. Abra o EloADV e escolha **Conferir número**.
2. Informe o **número da OAB** do advogado, o **estado da inscrição** e o **telefone que mandou a mensagem**.
3. Leia a resposta.

- **Número autorizado.** O advogado cadastrou e autorizou esse número.
- **Número não confirmado.** Fale com o advogado por um telefone que você já conhece.
- **Não foi possível conferir.** Confira os dados e tente de novo.

A consulta mostra só a resposta sobre aquele telefone. Se a mensagem pedir dinheiro, fale com seu advogado pelo número que você já usa.

![Exemplo de Conferir número no WhatsApp e as três respostas possíveis](docs/images/eloadv-check-whatsapp.webp)

*Consulta ilustrada em uma conversa de exemplo no WhatsApp.* [Exemplo de conversa publicado pela Meta](https://about.fb.com/br/wp-content/uploads/sites/11/2024/06/PortugueseBR_WhatsApp_Conversation_Meta-Verified.png?resize=960%2C541&w=960)

<details>

<summary>Veja como conferir um número</summary>

![Animação do cliente escolhendo Conferir número, preenchendo os dados e lendo a resposta](docs/images/eloadv-check.gif)

</details>

## Confirmar conversa

Quer saber se é mesmo seu advogado falando com você? Aceite primeiro o convite dele. Depois que ele aprovar, você pode fazer um pedido.

1. Escolha **Confirmar conversa** e informe o telefone que falou com você.
2. O advogado confere se está usando aquele telefone. Depois responde se reconhece a conversa. Ele tem até cinco minutos para responder.
3. Se ele confirmar, você vê o número, a hora e até quando a resposta vale.

O advogado também pode confirmar uma conversa feita por um número novo. Para autorizar esse número para outras consultas, ele precisa adicioná-lo em **Meus números**.

![Telas do Android e uma conversa ilustrada no WhatsApp mostram como confirmar um pedido](docs/images/eloadv-auth.webp)

<details>

<summary>Veja como confirmar uma conversa</summary>

![Animação com telas reais do Android mostrando o pedido, a decisão e até quando a confirmação vale](docs/images/eloadv-auth.gif)

</details>

## Para advogados

- **Criar conta.** No app Android, informe CPF, OAB, estado, WhatsApp e senha. Sua identidade precisa ser conferida antes de liberar números reais.
- **Meus números.** Adicione seus telefones e confirme quais usa para atender. Se perder um celular, suspenda o número. Para suspender todos, toque em **Ajustes → Perda ou roubo**.
- **Convidar cliente.** Digite um nome que só você vê e crie um convite. Ele vale dez minutos e pode ser usado uma vez. Confirme quem aceitou antes de aprovar.
- **Pedidos.** Veja quem quer confirmar uma conversa. Confira o número e responda.

![Telas do Android para criar conta, ver números autorizados e ver números suspensos](docs/images/eloadv-canais.webp)

![Telas do Android para fazer um convite e ver quem já pode pedir confirmação](docs/images/eloadv-pareamento.webp)

<details>

<summary>Veja as telas do app</summary>

[Cadastro](docs/images/android/cadastro-claro.webp) · [Confirmação de identidade](docs/images/android/validacao-pendente-claro.webp) · [Meus números](docs/images/android/canais-claro.webp) · [Números suspensos](docs/images/android/canais-suspensos-claro.webp) · [Convite](docs/images/android/pareamento-claro.webp) · [Clientes](docs/images/android/clientes-claro.webp) · [Pedido](docs/images/android/auth-temporario-claro.webp) · [Resposta](docs/images/android/aprovacao-auth-claro.webp) · [Conversa confirmada](docs/images/android/auth-confirmado-escuro.webp) · [Tema escuro](docs/images/android/painel-escuro.webp)

</details>

## OAB e plataformas

**OAB.** O EloADV usa o número de inscrição e o estado para encontrar o cadastro certo. Para conferir a inscrição do profissional, use os [serviços oficiais da OAB](https://consulta.oab.org.br/) ou o [ConfirmADV](https://confirmadv.oab.org.br/).

<img src="docs/images/marcas/whatsapp.png" width="34" alt=""> **WhatsApp.** Se receber uma mensagem sobre seu processo, abra o EloADV e confira o telefone que entrou em contato.

<img src="docs/images/marcas/telegram.png" width="23" alt=""> **Telegram.** Se você tiver o telefone de quem enviou a mensagem, use a mesma consulta.

## Provas na Stellar

O EloADV usa **provas de conhecimento zero** para comprovar se um telefone faz parte de um registro de atendimento. A prova mantém os números como dados privados e permite verificar a resposta da consulta. O verificador Soroban foi implantado com o Caatinga na testnet da Stellar. [Ver contrato no Stellar Lab](https://lab.stellar.org/r/testnet/contract/CCYC6ACNPLRRGHX4EBF6OLSH2GDM5XLWKSA7QGEZN3IMGIDTMLPNI35W)

| Caso na testnet | Resultado da prova | Transação |
| --- | --- | --- |
| Número autorizado | Aceita | [Ledger 6229665](https://stellar.expert/explorer/testnet/tx/5d24ee2c97486c33b90e31db9ff1994263af40eb7c992da384cedef789ccae3b) |
| Número sem confirmação | Aceita | [Ledger 6229666](https://stellar.expert/explorer/testnet/tx/f994d3f47e5c1ad35ddfe1d852c35aff35820a19e4d15682199e03ba580212f4) |
| Resultado adulterado | Rejeitada | [Ledger 6229667](https://stellar.expert/explorer/testnet/tx/de9f6f8b5ecda2c4a5bd0fa30ba9d34e3357242ffd82d9c0bcfbe790df976319) |

A prova de um número sem confirmação é válida quando comprova que o número está fora do registro. Alterar a resposta de uma prova existente faz o verificador rejeitá-la. Os três casos usaram dados fictícios. [Circuito, testes e detalhes da verificação](zk/)

<details>

<summary>Código e testes</summary>

O backend Rust atende a interface web. As telas Android foram feitas em Kotlin e Jetpack Compose. O circuito em Circom e o contrato Soroban verificam as provas com dados de exemplo na testnet.

- [Núcleo em Rust](crates/core/) e [API](docs/API.md)
- [Página web](apps/web/)
- [Aplicativo Android em Kotlin](apps/android/)
- [Testes das regras](crates/core/tests/scenario.rs) e [testes da API](crates/api/tests/demo.rs)
- [Marca do EloADV](docs/images/eloadv-marca.svg)

</details>
