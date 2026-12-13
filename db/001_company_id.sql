begin;

alter table client       add column if not exists company_id bigint;
alter table deal         add column if not exists company_id bigint;
alter table conversation add column if not exists company_id bigint;

update client       set company_id = (select min(id) from company) where company_id is null;
update deal         set company_id = (select min(id) from company) where company_id is null;
update conversation set company_id = (select min(id) from company) where company_id is null;

alter table client       alter column company_id set not null;
alter table deal         alter column company_id set not null;
alter table conversation alter column company_id set not null;

alter table client drop constraint if exists uk40thg0duhy5k8b9k9bbl9nran;

commit;