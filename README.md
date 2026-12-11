# economiza-api

Backend do [Economiza](https://github.com/Robson-vieira3424/Economiza). Spring Boot 4, Java 21, Postgres.

> **Ainda não compilou.** Este código foi escrito num ambiente sem acesso ao
> Maven Central, então nunca passou por `javac`. Rode `./mvnw clean test`
> antes de confiar em qualquer linha. O que *foi* verificado são as
> migrations: os 43 statements passaram pelo parser do próprio Postgres
> (libpg_query), corpos plpgsql incluídos.

## O desenho em três frases

O tenant é a **Conta**, não o usuário: `Usuario ──< Membro >── Conta ──< dados`.
Usuário sozinho é uma Conta com um Membro, o que deixa dividir finanças depois
(casal, família) sem migrar todas as tabelas. O isolamento mora no banco, em
Row Level Security — não nos repositórios.

## Subir

```bash
cp .env.example .env     # troque as senhas e o JWT_SECRET
docker compose up --build
```

Sem Docker, com um Postgres à mão:

```bash
export $(grep -v '^#' .env | xargs)
./mvnw spring-boot:run
```

## As duas coisas que não se mexe

**1. `conta_id` nunca vem do body.** Só do header `X-Conta-Id`, validado contra
`membro` no `TenantFilter`. Se viesse do body, bastaria trocar um campo no JSON
para escrever na conta de outro.

**2. Conta inexistente e conta alheia devolvem o mesmo 404.** Um 403
confirmaria que a conta existe, o que permite varrer ids para descobrir contas
de outros.

## Por que RLS e não `where conta_id = ?`

Filtrar na aplicação funciona até alguém escrever um método novo seis meses
depois e esquecer o `WHERE`. Aí vaza, e nada acusa. Com `app.conta_id` setado
na conexão (`TenantAwareDataSource`), a policy filtra **toda** query, inclusive
as herdadas do `JpaRepository` e as que ainda não foram escritas.

Daí os repositórios não terem nenhum filtro de conta. Não é descuido: é o
ponto. `findById` de registro de outra conta volta vazio.

Três detalhes que sustentam isso:

- **`force row level security`** nas tabelas. Sem ele o dono da tabela ignora a
  policy, e em dev a aplicação quase sempre conecta como dono. Por isso a app
  entra como `economiza_app` e a migration com outro usuário.
- **`with check`** além do `using`. Só `using` esconderia a leitura e deixaria
  **escrever** na conta alheia.
- **Reset no `close()`** da conexão, mais reaplicação em todo empréstimo. Os
  dois juntos significam que esquecer um não vaza nada. É o que o teste
  `conexaoDevolvidaAoPoolNaoCarregaTenant` cobre.

E `spring.jpa.open-in-view=false`: com ele ligado a conexão fica presa à
requisição e o tenant sobrevive fora da transação.

## FK composta

```sql
foreign key (conta_id, categoria_id) references categoria (conta_id, id)
```

Impede lançamento da conta A apontar categoria da conta B. É a parte do
isolamento que a RLS **não** cobre — ela filtra linhas, não valida referências
cruzadas.

## Ids vêm do cliente

`BaseEntity` tem id atribuído, nunca gerado pelo banco. O app é offline-first:
o usuário lança um gasto no mercado sem sinal e o registro precisa de
identidade naquele momento. Com sequence o id só nasceria no servidor, o
registro ficaria sem identidade até sincronizar, e reenviar duplicaria. Com
UUID vindo do aparelho, o sync é idempotente — `POST /categorias` repetido
devolve o que já existe em vez de criar outro.

É também por isso que a API **não semeia** as categorias padrão: elas nascem no
app (`constants/categorias.ts` no front) e sobem no primeiro sync com o id que
o aparelho gerou. Semear nos dois lados daria duas fontes de verdade.

## Sync

Toda tabela de dado tem `atualizado_em` (trigger no banco, não na aplicação) e
`removido_em`. O tombstone não é preciosismo: delete físico não sincroniza — o
cliente offline nunca descobre que o registro saiu.

## Endpoints

Tudo exige `Authorization: Bearer <jwt>`, e tudo menos `/auth/**` e `/contas`
exige `X-Conta-Id`.

| | |
|---|---|
| `POST /auth/register` | cria usuário + primeira conta, devolve token e contas |
| `POST /auth/login` | token e contas |
| `GET /contas` | contas do usuário — é como o cliente descobre o `X-Conta-Id` |
| `POST /contas` | nova conta |
| `GET /categorias?incluirArquivadas=` | |
| `POST /categorias` | id opcional, vindo do cliente |
| `PUT /categorias/{id}` | |
| `PATCH /categorias/{id}/arquivar` · `/reativar` | |
| `DELETE /categorias/{id}` | só se nunca teve lançamento; com lançamento, arquive |
| `GET /lancamentos?mes=2026-12` ou `?de=&ate=` | |
| `POST /lancamentos` · `PUT /lancamentos/{id}` | |
| `DELETE /lancamentos/{id}` | tombstone |
| `GET /recorrentes` · `POST` · `PUT /{id}` · `DELETE /{id}` | |
| `POST /recorrentes/gerar?mes=2026-12` | materializa os lançamentos do mês; idempotente |
| `GET /caixinhas` · `POST` · `PUT /{id}` · `DELETE /{id}` | |
| `GET /caixinhas/{id}/extrato` | |
| `POST /caixinhas/{id}/aportar` · `/sacar` | valor sempre positivo; o sinal é do endpoint |
| `GET /resumo?mes=2026-12` | receitas, gastos, sobra e o rateio sugerido |

Categoria com lançamento é **arquivada**, nunca apagada — senão todo relatório
antigo perde nome e cor.

## Testes

`TenantIsolamentoTest` são os testes de vazamento. Se um deles quebra, dado de
um usuário está visível para outro e nada mais importa até consertar.

Rodam contra Postgres de verdade, porque o que está sendo testado é a RLS —
banco em memória não tem policy e passaria em tudo sem provar nada. Sem
`DB_HOST` no ambiente eles são pulados. E precisam conectar como
`economiza_app`: como dono do schema, a policy é ignorada e eles passam
falsamente.

## Recorrentes: a geração é idempotente

`POST /recorrentes/gerar?mes=` pode rodar quantas vezes quiser, por duas
razões:

**O id da ocorrência é derivado**, não sorteado: `md5(recorrenteId + ":" + mês)`.
Rodar de novo chega no mesmo id, então não duplica — e, como o app também pode
gerar offline, os dois lados chegam ao **mesmo** id em vez de criarem dois
lançamentos para a mesma conta de luz.

**A checagem usa `existsById`**, que vê também os removidos. Se você apagou a
ocorrência deste mês, gerar de novo não a ressuscita.

Ocorrência marcada como `editado` nunca é tocada — é a regra do calendário:
mexer na série não desfaz o ajuste de um dia só.

E o dia de vencimento é limitado ao tamanho do mês: dia 31 em fevereiro cai no
dia 28 (ou 29). Sem isso, todo recorrente com vencimento depois do dia 28
estouraria em algum mês do ano.

## Caixinhas

Saldo **não é coluna** — é a soma dos movimentos. Coluna de saldo é a primeira
coisa a dessincronizar. A listagem traz todos os saldos numa consulta agrupada,
não uma por caixinha.

Aporte e saque são endpoints separados e o valor vai sempre positivo: um único
endpoint aceitando sinal deixaria o cliente mandar negativo num "aporte" e
passar por cima da checagem de saldo.

A soma dos `pctRateio` não pode passar de 100% — três caixinhas em 50% cada
prometeriam 150% da sobra. E o rateio sugerido é limitado ao que **falta** em
cada caixinha: sugerir R$300 para uma que precisa de R$80 faria você trancar
dinheiro sem motivo. A diferença aparece em `sobraNaoAlocada`.

## Falta

- Endpoint de delta para o sync (`?desde=`)
- Convidar membro para uma conta
- `Membro.papel` ainda não restringe nada: DONO e MEMBRO podem o mesmo
