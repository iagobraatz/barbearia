create extension if not exists btree_gist;
create table cliente (id bigserial primary key, nome varchar(100) not null, telefone varchar(20));
create table barbeiro (id bigserial primary key, nome varchar(100) not null);
create table servico (id bigserial primary key, nome varchar(100) not null,
  preco numeric(10,2) not null, duracao_minutos int not null check (duracao_minutos > 0));
create table agendamento (id bigserial primary key,
  cliente_id bigint not null references cliente,
  barbeiro_id bigint not null references barbeiro,
  servico_id bigint not null references servico,
  inicio timestamp not null, fim timestamp not null,
  status varchar(20) not null,
  constraint sem_conflito exclude using gist
    (barbeiro_id with =, tsrange(inicio, fim) with &&) where (status <> 'CANCELADO'));
