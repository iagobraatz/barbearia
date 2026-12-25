create table usuario (id bigserial primary key, login varchar(50) not null unique,
  senha varchar(100) not null, perfil varchar(20) not null check (perfil in ('ADMIN', 'ATENDENTE')));
