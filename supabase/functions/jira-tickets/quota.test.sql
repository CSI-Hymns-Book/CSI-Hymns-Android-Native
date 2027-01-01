-- Run on an empty local Postgres, never on the live project:
--   psql -v ON_ERROR_STOP=1 -d <scratch database> -f quota.test.sql
\set QUIET on
begin;
do $$ begin
  create role anon; create role authenticated; create role service_role;
exception when duplicate_object then null; end $$;
alter role service_role bypassrls; -- as on Supabase
\ir quota.sql
\ir quota.sql

create function pg_temp.take(p_reporter text) returns text language sql as $$
  select public.take_jira_quota(jsonb_build_array(
    jsonb_build_object('bucket', p_reporter, 'max', 2, 'seconds', 86400),
    jsonb_build_object('bucket', 'all', 'max', 3, 'seconds', 86400)))
$$;

insert into public.jira_request_quota values ('old', now() - interval '3 days', 1);
grant usage on schema public to anon, service_role;
set local role service_role;
do $$ begin
  assert pg_temp.take('a') is null, 'first request passes';
  assert pg_temp.take('a') is null, 'second request passes';
  assert pg_temp.take('a') = 'a', 'third request is over the reporter limit';
  assert (select hits from public.jira_request_quota where bucket = 'all') = 2, 'a blocked reporter does not use the total';
  assert pg_temp.take('b') is null, 'another reporter still passes';
  assert pg_temp.take('c') = 'all', 'the total limit holds across reporters';
  assert not exists (select from public.jira_request_quota where bucket = 'old'), 'old rows are removed';
end $$;

set local role anon;
do $$ begin
  begin
    perform public.take_jira_quota('[]');
    raise exception 'anon could call take_jira_quota';
  exception when insufficient_privilege then null; end;
  begin
    perform * from public.jira_request_quota;
    raise exception 'anon could read jira_request_quota';
  exception when insufficient_privilege then null; end;
end $$;
rollback;
\echo quota.sql: all checks passed
