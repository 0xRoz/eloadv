# Prova da consulta EloADV na Stellar

O circuito verifica se um número consultado está entre quatro posições de um registro privado de atendimento. Ele devolve um bit de resposta. O contrato Soroban verifica uma prova Groth16 sobre BLS12-381 com a chave de verificação embutida pelo Caatinga. A interface web continua sendo o ambiente para experimentar os fluxos com dados fictícios. [Caatinga ZK](https://github.com/Dione-b/caatinga/blob/main/docs/zk.md) · [SDK Soroban](https://developers.stellar.org/docs/build/smart-contracts/overview)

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

| Caso | Bit público | Resultado esperado do verificador |
| --- | --- | --- |
| Consulta com número autorizado | `1` | `true` |
| Consulta com número sem confirmação | `0` | `true` |
| Prova do primeiro caso com o bit público alterado | `0` | `false` |

A referência em Python calcula os compromissos de forma independente e o executor compara os sinais com o `public.json` produzido pelo Caatinga. A prova adulterada reaproveita a mesma prova do primeiro caso e altera apenas o bit informado ao contrato. O executor exige retorno `false` e confirmação da transação pelo RPC para registrar a rejeição. [Enviar uma invocação](https://developers.stellar.org/docs/tools/cli/stellar-cli#stellar-contract-invoke) · [Confirmar transação por RPC](https://developers.stellar.org/docs/data/apis/rpc/api-reference/methods/getTransaction)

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
| Resultado de uma invocação de leitura | O Stellar CLI pode devolver a simulação em modo padrão. O executor usa `--send=yes` e consulta o hash pelo RPC para obter evidência da transação. [Stellar CLI](https://developers.stellar.org/docs/tools/cli/stellar-cli#stellar-contract-invoke) |

Veja a [atribuição dos componentes reutilizados](NOTICE.md).
