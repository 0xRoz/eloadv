# EloADV — Verificação de canais contra o golpe do falso advogado

O EloADV ajuda advogados e clientes a verificar canais de contato e confirmar comunicações suspeitas. Quem recebe uma mensagem sobre um processo, uma cobrança ou um pedido de Pix pode consultar o número antes de responder, compartilhar dados ou fazer um pagamento.

No golpe do falso advogado, impostores se passam pelo profissional para abordar clientes por aplicativos como o WhatsApp. O **Check** consulta o cadastro de canais autorizados, e o **Auth** permite pedir uma confirmação ao advogado com quem o cliente tem um vínculo. [Sobre o golpe do falso advogado na OAB](https://www.oab.org.br/util/print/63317?print=Noticia)

## Check — Consulta de canais autorizados

A consulta é aberta. Ela combina o número que entrou em contato, a inscrição do advogado na OAB e a UF de registro. A resposta mostra apenas a situação daquele canal no registro do EloADV.

| Resultado | O que informa |
| --- | --- |
| **Canal autorizado** | O número consta como autorizado para a OAB/UF consultada. |
| **Canal não confirmado** | A consulta retornou sem autorização vigente para o número e a OAB/UF informados. |
| **Não foi possível verificar** | Consulta indisponível ou dados fora do formato aceito. |

![Consulta Check no EloADV com OAB, UF, número e resultado Canal não confirmado](docs/images/eloadv-check-verificacao-de-canal.png)

## Auth — Confirmação de uma comunicação

O Auth parte de um vínculo entre advogado e cliente. O advogado gera um convite de uso único, o cliente aceita e o advogado aprova o pareamento. A partir desse vínculo, o cliente pode solicitar a confirmação de um número específico e receber a decisão do advogado.

A aprovação exige que o canal de origem corresponda ao número consultado e que o vínculo e a autorização estejam vigentes. Uma origem divergente encerra o pedido como **inconclusivo**. Cada solicitação tem prazo e cada decisão vale para aquele pedido. Quando o resultado é **confirmado**, o cliente vê o número, a plataforma, o horário e a validade da confirmação.

![Solicitações Auth no EloADV com um contato confirmado e outro inconclusivo](docs/images/eloadv-auth-confirmacao-de-contato.png)

## Gestão de canais e suspensão de emergência

O advogado cadastra e autoriza seus canais de atendimento. Em caso de perda de acesso ou suspeita de comprometimento, pode suspender um número ou todos os canais. O Check passa a refletir a suspensão e as confirmações Auth vinculadas ao canal suspenso perdem a validade.

## Arquitetura

O servidor em Rust/Axum aplica as regras de autorização, pareamento e expiração em uma API HTTP. A interface é servida pelo mesmo binário. Os testes cobrem as consultas, o uso único de convites, a correspondência da origem e a invalidação de confirmações. [Referência da API](docs/API.md)
