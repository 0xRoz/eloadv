# EloADV — Verificação de contatos contra o golpe do falso advogado

O EloADV ajuda a verificar se um número de contato foi autorizado por um advogado. Na jornada do produto, o cliente faz a consulta pelo **WhatsApp**. O advogado se cadastra pelo **aplicativo EloADV**, autoriza seus canais de atendimento e responde a pedidos de confirmação.

![Ilustração do EloADV com a consulta do cliente no WhatsApp e o cadastro profissional do advogado no aplicativo](docs/images/eloadv-whatsapp-e-app.jpg)

*Ilustração dos fluxos do cliente e do advogado no EloADV.*

## Cliente — consulta Check pelo WhatsApp

Ao receber uma mensagem sobre um processo, uma cobrança ou um pedido de Pix, a pessoa abre a conversa com o EloADV no WhatsApp e escolhe **Check**. Ela informa o número que entrou em contato, a inscrição do advogado na OAB e a UF de registro. O bot retorna apenas a situação daquele número antes que a pessoa decida responder, compartilhar dados ou fazer um pagamento. [Orientações da OAB sobre o golpe do falso advogado](https://www.oab.org.br/noticia/63063/oab-lanca-campanha-nacional-e-plataforma-de-verificacao-contra-golpe-do-falso-advogado)

| Resultado | O que informa |
| --- | --- |
| **Canal autorizado** | O número consta como autorizado para a OAB/UF consultada. |
| **Canal não confirmado** | A consulta retornou sem autorização vigente para o número e a OAB/UF informados. |
| **Não foi possível verificar** | Consulta indisponível ou dados fora do formato aceito. |

O Check é uma consulta aberta. O resultado vem do registro vigente e pode ser obtido enquanto o advogado está offline.

## Advogado — cadastro e canais no aplicativo

O advogado inicia o cadastro no app com CPF e OAB/UF. A identidade profissional exige validação independente. Para cadastrar um canal de atendimento, o advogado confirma o controle do número pelo WhatsApp e autoriza aquele canal no app.

Se um número for perdido ou comprometido, o advogado pode suspender aquele canal ou todos os canais de atendimento no app. O Check passa a refletir a suspensão, e as confirmações Auth vinculadas ao canal suspenso perdem a validade.

## Auth — confirmação entre WhatsApp e aplicativo

O advogado gera um convite de uso único no app. O cliente aceita o convite pelo WhatsApp, e o advogado confirma o vínculo. Depois do pareamento, o cliente solicita **Auth** para um número específico pelo WhatsApp. O advogado recebe o pedido no aplicativo e decide se confirma ou recusa a comunicação com aquele cliente.

A confirmação exige que o canal observado corresponda ao número consultado e que o vínculo e a autorização estejam vigentes. Se a origem divergir, o resultado é inconclusivo. Cada solicitação tem prazo e aceita uma única decisão. O bot entrega o resultado pelo WhatsApp. Quando o contato é confirmado, o cliente recebe o número, a plataforma, o horário da aprovação e até quando ela vale.

## Arquitetura

O núcleo em Rust aplica as regras de consulta, autorização, pareamento e expiração pela API HTTP. Os testes cobrem a suspensão de canais, o uso único de convites, a correspondência da origem e a invalidação de confirmações. [Referência da API](docs/API.md)
