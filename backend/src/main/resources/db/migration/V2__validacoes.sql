alter table servico add constraint preco_valido check (preco >= 0);
alter table agendamento
  add constraint status_valido check (status in ('AGENDADO', 'CONCLUIDO', 'CANCELADO')),
  add constraint periodo_valido check (fim > inicio);
