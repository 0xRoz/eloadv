# API do EloADV

A API HTTP usa JSON para consultar canais, gerenciar vínculos e acompanhar solicitações Auth. Cada sessão mantém em memória seus perfis de advogado e cliente e o respectivo registro de canais.

## Rotas

| Método e caminho | Resultado |
|---|---|
| `GET /` | Interface web responsiva. |
| `GET /healthz` | Texto `ok` quando o processo responde. |
| `POST /api/v1/check` | Objeto com o campo `result`. A consulta dispensa conta. |
| `GET /api/v1/demo` | Abre ou carrega uma sessão e retorna a visão do perfil ativo. |
| `POST /api/v1/demo/actions` | Executa uma ação na sessão e retorna a visão atualizada. |

As requisições POST usam `Content-Type: application/json`. O cookie `eloadv_demo` identifica a sessão e leva os atributos `HttpOnly` e `SameSite=Strict`. Com `ELOADV_SECURE_COOKIE=true`, ele também leva `Secure`. As ações da sessão usam o valor `csrf` recebido de `GET /api/v1/demo` no cabeçalho `X-Eloadv-CSRF`. A ação `reset` troca esse valor. O Check aceita consultas com ou sem cookie.

## Check

Os campos `registration`, `region` e `number` são textos. Os formatos aceitos são `DEMO-NNNN` para a inscrição, a sigla de uma UF brasileira e `+55 (00) 00000-NNNN` para o número. O resultado é `authorized`, `unconfirmed` ou `unavailable`. Uma inscrição desconhecida no formato aceito recebe o mesmo resultado de um canal ausente ou suspenso. A consulta sem sessão usa o registro de exemplo. Uma consulta com sessão lê o registro correspondente.

```sh
curl -fsS http://127.0.0.1:8080/api/v1/check \
  -H 'Content-Type: application/json' \
  --data '{"registration":"DEMO-1001","region":"SP","number":"+55 (00) 00000-0001"}'
```

O servidor devolve `{"result":"authorized"}` para esse canal no cenário inicial. Um corpo JSON malformado recebe HTTP 400 com `unavailable`. Uma sessão expirada recebe HTTP 401 com `unavailable`. O limite de 240 consultas por minuto é compartilhado pelo processo e retorna HTTP 429 com `unavailable`.

## Sessão

A resposta sempre inclui `mode`, `role` e `csrf`. O perfil `lawyer` recebe `registration`, `region`, `channels`, `pairing` e `requests`. Seu `pairing` tem `status` e, enquanto existe um convite válido, `invitation` com `code` e `expires_at`. O perfil `client` recebe `pairing` como estado e `requests`. Um pedido no perfil cliente só inclui `footprint` quando o Auth foi confirmado e segue válido.

O campo `action` identifica a ação. Seus parâmetros ficam no mesmo objeto JSON.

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
| `observe_auth` | Advogado | `request_id` e `channel_id` do canal de origem selecionado na sessão |
| `decide_auth` | Advogado | `request_id` e `decision` igual a `approve` ou `reject` |

Os erros nas rotas da sessão devolvem `{"error":{"code":"...","message":"..."}}`. Campos de horário usam segundos Unix. O convite tem validade de dez minutos e o pedido Auth tem validade de cinco minutos. Uma origem divergente encerra o pedido como `inconclusive`. Suspender ou reautorizar o canal invalida a observação anterior. Suspender ou substituir o vínculo invalida as confirmações ligadas à versão anterior.

O processo aceita até 128 sessões simultâneas. Cada sessão expira após duas horas de inatividade e pode conter até 12 canais e 32 solicitações.
