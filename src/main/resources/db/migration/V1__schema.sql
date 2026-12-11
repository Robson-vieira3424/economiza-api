-- Economiza — schema inicial.
--
-- Tenant = conta. Toda tabela de dado carrega conta_id.
-- Ver docs/MULTITENANCY.md no repositório do app.

create extension if not exists pgcrypto;
create extension if not exists citext;

/* ------------------------- identidade ------------------------- */

create table usuario (
  id         uuid primary key default gen_random_uuid(),
  nome       text   not null,
  email      citext not null unique,
  senha_hash text   not null,
  criado_em  timestamptz not null default now()
);

create table conta (
  id        uuid primary key default gen_random_uuid(),
  nome      text not null,
  dono_id   uuid not null references usuario(id),
  criada_em timestamptz not null default now()
);

create table membro (
  conta_id   uuid not null references conta(id) on delete cascade,
  usuario_id uuid not null references usuario(id) on delete cascade,
  papel      text not null check (papel in ('DONO','MEMBRO')),
  entrou_em  timestamptz not null default now(),
  primary key (conta_id, usuario_id)
);

create index membro_usuario_idx on membro (usuario_id);

/* --------------------------- dados ---------------------------- */
--
-- atualizado_em e removido_em existem por causa da sincronização:
-- o app é offline-first, então o cliente precisa puxar deltas
-- ("o que mudou desde X") e precisa saber o que foi APAGADO.
-- Delete físico não sincroniza: o cliente nunca descobre que o
-- registro sumiu. Por isso tombstone.

create table categoria (
  id            uuid not null default gen_random_uuid(),
  conta_id      uuid not null references conta(id) on delete cascade,
  nome          text not null,
  cor           text not null,
  icone         text not null,
  escopo        text not null check (escopo in ('GASTO','RECEITA','AMBOS')),
  arquivada     boolean not null default false,
  ordem         int not null default 0,
  criado_em     timestamptz not null default now(),
  atualizado_em timestamptz not null default now(),
  removido_em   timestamptz,
  primary key (id),
  unique (conta_id, id)
);

-- Nome único só entre as vivas e ativas: arquivar libera o nome.
create unique index categoria_nome_idx
  on categoria (conta_id, lower(nome))
  where removido_em is null and not arquivada;

create table recorrente (
  id             uuid not null default gen_random_uuid(),
  conta_id       uuid not null references conta(id) on delete cascade,
  categoria_id   uuid not null,
  nome           text not null,
  valor          numeric(12,2) not null check (valor > 0),
  tipo           text not null check (tipo in ('GASTO','RECEITA')),
  dia_vencimento int  not null check (dia_vencimento between 1 and 31),
  inicio         date not null,
  fim            date,
  parcelas_total int check (parcelas_total > 0),
  ativo          boolean not null default true,
  criado_em      timestamptz not null default now(),
  atualizado_em  timestamptz not null default now(),
  removido_em    timestamptz,
  primary key (id),
  unique (conta_id, id),
  -- FK COMPOSTA: impede recorrente da conta A apontar categoria da conta B.
  -- É a parte do isolamento que a RLS não cobre.
  foreign key (conta_id, categoria_id) references categoria (conta_id, id),
  check (fim is null or fim >= inicio)
);

create table lancamento (
  id            uuid not null default gen_random_uuid(),
  conta_id      uuid not null references conta(id) on delete cascade,
  categoria_id  uuid not null,
  recorrente_id uuid,
  data          date not null,
  valor         numeric(12,2) not null check (valor > 0),
  tipo          text not null check (tipo in ('GASTO','RECEITA')),
  descricao     text,
  criado_por    uuid not null references usuario(id),
  -- Marca que o usuário editou esta ocorrência: mexer na regra do
  -- recorrente não sobrescreve lançamento editado na mão.
  editado       boolean not null default false,
  criado_em     timestamptz not null default now(),
  atualizado_em timestamptz not null default now(),
  removido_em   timestamptz,
  primary key (id),
  unique (conta_id, id),
  foreign key (conta_id, categoria_id)  references categoria (conta_id, id),
  foreign key (conta_id, recorrente_id) references recorrente (conta_id, id)
);

create table caixinha (
  id            uuid not null default gen_random_uuid(),
  conta_id      uuid not null references conta(id) on delete cascade,
  nome          text not null,
  alvo          numeric(12,2) not null check (alvo > 0),
  pct_rateio    numeric(5,4) not null default 0 check (pct_rateio between 0 and 1),
  cor           text not null,
  ordem         int not null default 0,
  criado_em     timestamptz not null default now(),
  atualizado_em timestamptz not null default now(),
  removido_em   timestamptz,
  primary key (id),
  unique (conta_id, id)
);

-- Saldo da caixinha NÃO é coluna: é aportes menos saques.
-- Coluna de saldo é a primeira coisa a dessincronizar.
create table movimento_caixinha (
  id            uuid not null default gen_random_uuid(),
  conta_id      uuid not null references conta(id) on delete cascade,
  caixinha_id   uuid not null,
  data          date not null,
  -- Aporte e saque na mesma tabela: são o mesmo fato com sinal
  -- diferente, e separados todo relatório vira union.
  valor         numeric(12,2) not null check (valor <> 0),
  motivo        text,
  criado_por    uuid not null references usuario(id),
  criado_em     timestamptz not null default now(),
  atualizado_em timestamptz not null default now(),
  removido_em   timestamptz,
  primary key (id),
  unique (conta_id, id),
  foreign key (conta_id, caixinha_id) references caixinha (conta_id, id)
);

/* -------------------------- índices --------------------------- */
-- Todo índice de consulta começa em conta_id: é a primeira coluna
-- de todo WHERE, porque a RLS a injeta em toda query.

create index lancamento_data_idx      on lancamento (conta_id, data desc) where removido_em is null;
create index lancamento_categoria_idx on lancamento (conta_id, categoria_id) where removido_em is null;
create index lancamento_sync_idx      on lancamento (conta_id, atualizado_em);
create index recorrente_ativo_idx     on recorrente (conta_id, ativo) where removido_em is null;
create index movimento_caixinha_idx   on movimento_caixinha (conta_id, caixinha_id) where removido_em is null;

/* ------------------- atualizado_em automático ------------------ */
-- Na aplicação isso seria esquecido em algum update solto.

create or replace function toca_atualizado_em() returns trigger
language plpgsql as $$
begin
  new.atualizado_em := now();
  return new;
end;
$$;

create trigger categoria_toca before update on categoria
  for each row execute function toca_atualizado_em();
create trigger recorrente_toca before update on recorrente
  for each row execute function toca_atualizado_em();
create trigger lancamento_toca before update on lancamento
  for each row execute function toca_atualizado_em();
create trigger caixinha_toca before update on caixinha
  for each row execute function toca_atualizado_em();
create trigger movimento_caixinha_toca before update on movimento_caixinha
  for each row execute function toca_atualizado_em();
