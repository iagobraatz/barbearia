alter table agendamento add column preco_cobrado numeric(10,2);
update agendamento a set preco_cobrado = s.preco from servico s where s.id = a.servico_id;
alter table agendamento alter column preco_cobrado set not null;
