# Prova da consulta EloADV na Stellar

O circuito verifica se um número consultado está entre quatro posições de um registro privado de atendimento. Ele devolve um bit de resposta. O contrato Soroban na testnet verifica provas Groth16 sobre BLS12-381 com a chave de verificação embutida pelo Caatinga. [Caatinga ZK](https://github.com/Dione-b/caatinga/blob/main/docs/zk.md) · [SDK Soroban](https://developers.stellar.org/docs/build/smart-contracts/overview)

## Resultados na testnet

O verificador foi implantado com Caatinga 3.14.2 na Stellar em 13 de dezembro de 2026. Os três casos chamaram `verify_proof_embedded` no contrato abaixo. [Abrir no Stellar Lab](https://lab.stellar.org/r/testnet/contract/CCYC6ACNPLRRGHX4EBF6OLSH2GDM5XLWKSA7QGEZN3IMGIDTMLPNI35W)

`CCYC6ACNPLRRGHX4EBF6OLSH2GDM5XLWKSA7QGEZN3IMGIDTMLPNI35W`

| Caso | Bit público | Retorno do verificador | Transação confirmada |
| --- | --- | --- | --- |
| Número autorizado | `1` | `true` | [Ledger 6229665](https://stellar.expert/explorer/testnet/tx/5d24ee2c97486c33b90e31db9ff1994263af40eb7c992da384cedef789ccae3b) |
| Número sem confirmação | `0` | `true` | [Ledger 6229666](https://stellar.expert/explorer/testnet/tx/f994d3f47e5c1ad35ddfe1d852c35aff35820a19e4d15682199e03ba580212f4) |
| Resultado adulterado | `0` | `false` | [Ledger 6229667](https://stellar.expert/explorer/testnet/tx/de9f6f8b5ecda2c4a5bd0fa30ba9d34e3357242ffd82d9c0bcfbe790df976319) |

As duas provas válidas tiveram os sete sinais públicos conferidos pela referência independente em Python. A transação do terceiro caso foi registrada com sucesso e o contrato retornou `false`. Ela usou a mesma prova do primeiro caso com apenas o bit público trocado. [API de consulta da Stellar](https://developers.stellar.org/docs/data/apis/rpc/api-reference/methods/getTransaction)

## O que a prova verifica

As entradas privadas são as posições, o número consultado e os dois valores aleatórios usados nos compromissos SHA-256. Os sinais públicos, em ordem, são `authorized`, os dois inteiros de 128 bits do compromisso do registro, os dois do compromisso da consulta, `version` e `requestNonce`. O verificador vincula o conjunto completo desses sinais à prova apresentada.

Cada posição guarda uma flag booleana e um número nacional brasileiro em um inteiro de cinco bytes menor que `100000000000`. Use zero para o preenchimento das posições inativas. O circuito compara as quatro posições com a consulta, considera apenas as ativas e calcula `authorized`. Os compromissos usam bytes em ordem big-endian.

| Compromisso | Entradas na ordem |
| --- | --- |
| Registro | `ELOR` (4 bytes), versão (4), salt (16), quatro posições com flag (1) e número (5) |
| Consulta | `ELOQ` (4 bytes), versão (4), nonce (8), salt (16), número (5) |

## Reproduza na testnet

O executor usa o Caatinga 3.14.2, o Stellar CLI, Rust com alvo `wasm32v1-none`, Python 3, Node.js 22+ e npm em Linux. Em ARM64, tenha Circom 2.1.9 ou mais recente disponível. O Caatinga localiza o binário pelo `PATH` ou por `CAATINGA_CIRCOM`. [Requisitos do Caatinga](https://github.com/Dione-b/caatinga/blob/main/docs/zk.md#requirements) · [Stellar CLI](https://developers.stellar.org/docs/tools/cli/install-cli)

Na raiz do repositório, rode o teste da codificação com Python. No Linux, `linux-tools.sh` prepara as ferramentas ausentes em um diretório do usuário. A etapa `build` gera o verificador e as duas provas válidas. A etapa `testnet` também faz o deploy e registra as três verificações em transações enviadas com `--send=yes`. Use um alias local do Stellar CLI com saldo de teste.

```sh
python3 -B -m unittest discover -s zk/scripts -p test_reference.py -v
bash zk/scripts/linux-tools.sh
bash zk/scripts/run.sh build
bash zk/scripts/run.sh testnet eloadv-zk
```

Os testes Python cobrem as posições do registro, o preenchimento, os limites da codificação e a variação dos compromissos. O executor compara o `public.json` das provas com essa referência, chama o verificador com `--send=yes` e consulta cada hash no RPC. [Código dos testes](scripts/test_reference.py) · [Executor das transações](scripts/invoke.mjs)

O ID do contrato fica em `zk/.run/eloadv-stellar/caatinga.artifacts.json`. Cada relatório em `zk/.run/eloadv-stellar/evidence/` contém os sinais públicos, o resultado, o ledger e o hash da transação. Essa pasta também recebe as provas, a chave de verificação gerada e as versões resolvidas das dependências. Consulte as transações na rede de teste. [Stellar Lab](https://lab.stellar.org/)

## Limites e ameaças

| Risco | Limite da demonstração |
| --- | --- |
| Trocar a prova ou o resultado da consulta | O contrato tem a chave compilada e valida todos os sinais públicos. O caso adulterado verifica a rejeição de um resultado modificado. |
| Apresentar um registro diferente do autorizado | O consumidor precisa conferir o compromisso e a versão aprovados. A referência da demonstração calcula o compromisso esperado a partir do registro sintético. |
| Trocar a consulta ou repetir uma prova | Os sinais vinculam o compromisso da consulta e o nonce. A aplicação precisa conferir a abertura da consulta e controlar os nonces aceitos. |
| Descobrir números por tentativa | A codificação prevê salts de 128 bits. As fixtures têm salts fixos e valores públicos por serem dados fictícios. Uma integração com dados reais exige salts independentes e imprevisíveis. |
| Exposição ao serviço de prova ou correlação | O gerador recebe as entradas privadas. Os compromissos, os nonces e o bit ficam públicos na testnet. |
| Confiar na cerimônia de desenvolvimento | A configuração de desenvolvimento do Caatinga é para a testnet. Uma aplicação de produção precisa de uma cerimônia apropriada e de revisão do circuito. |

A prova trata da resposta sobre o registro comprometido. Identidade profissional, controle de WhatsApp e atualização do registro são responsabilidades da aplicação que consome a prova.

## Registro de dificuldades com o Caatinga

| Observação | Evidência e efeito |
| --- | --- |
| Circom em Linux ARM64 | O suporte documentado da Caatinga requer um compilador Circom instalado nessa arquitetura. O script verifica a disponibilidade antes do build. [Tooling](https://github.com/Dione-b/caatinga/blob/main/docs/zk.md#requirements) |
| Preparação dos parâmetros BLS12-381 | A geração local de Powers of Tau para o grau 17 passou de uma hora no servidor ARM64. A execução confirmada reaproveitou os parâmetros da cerimônia pública de Cardano, já preparados para a fase 2 e conferidos por SHA-256. A chave do circuito foi gerada no servidor para o teste. [Parâmetros da cerimônia](https://github.com/p0tion-tools/cardano-ppot#prepared-and-truncated-files) |
| Resultado de uma invocação de leitura | O Stellar CLI pode devolver a simulação em modo padrão. O executor usa `--send=yes` e consulta o hash pelo RPC para obter evidência da transação. [Stellar CLI](https://developers.stellar.org/docs/tools/cli/stellar-cli#stellar-contract-invoke) |

Veja a [atribuição dos componentes reutilizados](NOTICE.md).
