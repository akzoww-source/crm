begin;

alter table conversation add column if not exists assignee_id bigint;
alter table message add column if not exists kind varchar(20);
alter table message add column if not exists author_id bigint;

update message set kind = 'MESSAGE' where kind is null;
alter table message alter column kind set not null;

commit;