-- Row Level Security.
--
-- O isolamento mora AQUI, no banco, e não nos repositórios da
-- aplicação. Um WHERE conta_id esquecido num repositório não vaza
-- nada; é a única defesa que não depende de ninguém lembrar.
--
-- usuario, conta e membro ficam FORA da RLS de propósito: o login e
-- a checagem de participação acontecem antes de existir tenant.
-- A proteção delas é a própria aplicação, e são as únicas consultas
-- que precisam filtrar conta na mão.

create or replace function conta_atual() returns uuid
language sql stable as $$
  -- missing_ok = true: sem SET LOCAL, devolve NULL em vez de estourar.
  -- NULL não casa com nada, então query sem tenant retorna zero
  -- linha. Falha fechada, que é como isso deve falhar.
  select nullif(current_setting('app.conta_id', true), '')::uuid
$$;

alter table categoria enable row level security;
-- force: sem isto o dono da tabela ignora a policy, e em dev a
-- aplicação quase sempre conecta como dono.
alter table categoria force row level security;
create policy tenant on categoria
  using      (conta_id = conta_atual())
  with check (conta_id = conta_atual());

alter table recorrente enable row level security;
-- force: sem isto o dono da tabela ignora a policy, e em dev a
-- aplicação quase sempre conecta como dono.
alter table recorrente force row level security;
create policy tenant on recorrente
  using      (conta_id = conta_atual())
  with check (conta_id = conta_atual());

alter table lancamento enable row level security;
-- force: sem isto o dono da tabela ignora a policy, e em dev a
-- aplicação quase sempre conecta como dono.
alter table lancamento force row level security;
create policy tenant on lancamento
  using      (conta_id = conta_atual())
  with check (conta_id = conta_atual());

alter table caixinha enable row level security;
-- force: sem isto o dono da tabela ignora a policy, e em dev a
-- aplicação quase sempre conecta como dono.
alter table caixinha force row level security;
create policy tenant on caixinha
  using      (conta_id = conta_atual())
  with check (conta_id = conta_atual());

alter table movimento_caixinha enable row level security;
-- force: sem isto o dono da tabela ignora a policy, e em dev a
-- aplicação quase sempre conecta como dono.
alter table movimento_caixinha force row level security;
create policy tenant on movimento_caixinha
  using      (conta_id = conta_atual())
  with check (conta_id = conta_atual());

-- A aplicação conecta neste role: sem BYPASSRLS e sem ser dono de
-- nenhuma tabela. Flyway roda com outro usuário.
-- A senha aqui é só pra subir local; em produção vem do ambiente.
do $$
begin
  if not exists (select 1 from pg_roles where rolname = 'economiza_app') then
    create role economiza_app login password 'troque-me';
  end if;
end;
$$;

grant usage on schema public to economiza_app;
grant select, insert, update, delete on all tables in schema public to economiza_app;
alter default privileges in schema public
  grant select, insert, update, delete on tables to economiza_app;
