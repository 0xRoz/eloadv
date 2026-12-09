# API da demonstração

A Web serve de primeira cliente da API HTTP com JSON. Esta versão atende a cenários fictícios. Cada cenário tem um advogado, um cliente de teste e um registro associado à sessão do navegador.

## Rotas

| Método e caminho | Resultado |
|---|---|
| `GET /` | Interface web responsiva. |
| `GET /healthz` | Texto `ok` quando o processo responde. |
| `POST /api/v1/check` | Objeto com o campo `result`. A consulta dispensa conta. |
| `GET /api/v1/demo` | Abre ou carrega uma sessão e retorna a visão do perfil de teste. |
| `POST /api/v1/demo/actions` | Aplica uma ação no cenário e retorna a visão atualizada. |

As requisições POST usam `Content-Type: application/json`. A sessão chega pelo cookie `eloadv_demo` com `HttpOnly` e `SameSite=Strict`. A opção `ELOADV_SECURE_COOKIE=true` acrescenta o atributo `Secure` para conexões HTTPS. As ações do cenário usam o valor `csrf` recebido de `GET /api/v1/demo` no cabeçalho `X-Eloadv-CSRF`. A ação `reset` troca esse valor. O Check funciona com ou sem cookie.

## Check

Envie `registration`, `region` e `number` como textos. O resultado é `authorized`, `unconfirmed` ou `unavailable`. Uma OAB de teste desconhecida recebe o mesmo resultado de um canal ausente ou suspenso. A consulta sem sessão usa o registro fictício inicial. Uma consulta com sessão lê o registro daquele cenário.

```sh
curl -fsS http://127.0.0.1:8080/api/v1/check \
  -H 'Content-Type: application/json' \
  --data '{"registration":"DEMO-1001","region":"SP","number":"+55 (00) 00000-0001"}'
```

O servidor devolve `{"result":"authorized"}` para esse canal no cenário inicial. Um corpo JSON malformado recebe HTTP 400 com `unavailable`. Uma sessão expirada recebe HTTP 401 com `unavailable`. O limite de 240 consultas por minuto é compartilhado pelo processo e retorna HTTP 429 com `unavailable`.

## Cenário

A resposta sempre inclui `mode`, `role` e `csrf`. O perfil `lawyer` recebe `registration`, `region`, `channels`, `pairing` e `requests`. Seu `pairing` tem `status` e, enquanto existe um convite válido, `invitation` com `code` e `expires_at`. O perfil `client` recebe `pairing` como estado e `requests`. Um pedido no perfil cliente só inclui `footprint` quando o Auth foi confirmado e segue válido.

Envie o nome no campo `action` e os parâmetros na mesma estrutura JSON.

| Ação | Perfil | Parâmetros |
|---|---|---|
| `switch_role` | Ambos | `role` igual a `lawyer` ou `client` |
| `reset` | Ambos | — |
| `add_channel` | Advogado | `number` |
| `observe_channel`, `authorize_channel`, `suspend_channel` | Advogado | `channel_id` a partir de `channels[].id` |
| `suspend_all_channels` | Advogado | — |
| `create_invite`, `approve_pairing`, `suspend_pairing` | Advogado | — |
| `redeem_invite` | Cliente | `code` |
| `request_auth` | Cliente | `number` |
| `observe_auth` | Advogado | `request_id` e `channel_id` do canal de origem simulado |
| `decide_auth` | Advogado | `request_id` e `decision` igual a `approve` ou `reject` |

Os erros nas rotas da sessão devolvem `{"error":{"code":"...","message":"..."}}`. Campos de horário usam segundos Unix. O convite tem validade de dez minutos e o pedido Auth tem validade de cinco minutos. Uma origem divergente encerra o pedido como `inconclusive`. Suspender ou reautorizar o canal invalida a observação anterior. Suspender ou substituir o vínculo invalida as confirmações ligadas à versão anterior.

O processo aceita até 128 sessões simultâneas. Cada sessão expira após duas horas de inatividade e pode conter até 12 canais e 32 solicitações. A integração real com WhatsApp, a verificação institucional e as credenciais de produção seguem no roteiro do projeto.
