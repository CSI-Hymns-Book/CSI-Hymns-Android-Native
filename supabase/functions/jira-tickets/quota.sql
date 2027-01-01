-- Request counters for the jira-tickets Edge Function. Run once in the Supabase SQL Editor.
-- Safe to run again.

create table if not exists public.jira_request_quota (
  bucket text not null,
  window_start timestamptz not null,
  hits integer not null default 0,
  primary key (bucket, window_start)
);

comment on table public.jira_request_quota is
  'Rate-limit counters for the jira-tickets Edge Function. Buckets are keyed hashes; rows are removed after two days.';

alter table public.jira_request_quota enable row level security;
revoke all on public.jira_request_quota from public, anon, authenticated;
grant select, insert, update, delete on public.jira_request_quota to service_role;

-- Counts one request against each limit in order, for example
--   [{"bucket": "create:reporter:<hash>", "max": 10, "seconds": 3600}, ...]
-- Returns the bucket that is over its limit, or null when the request may go ahead. It stops at the
-- first full bucket, so a blocked reporter cannot use up the shared daily limit.
create or replace function public.take_jira_quota(p_limits jsonb)
returns text
language plpgsql
security invoker
set search_path = ''
as $$
declare
  l record;
  v_window timestamptz;
  v_hits integer;
begin
  delete from public.jira_request_quota where window_start < now() - interval '2 days';

  for l in
    select e.value ->> 'bucket' as bucket,
           (e.value ->> 'max')::integer as max_hits,
           (e.value ->> 'seconds')::integer as seconds
    from jsonb_array_elements(p_limits) with ordinality as e(value, position)
    order by e.position
  loop
    v_window := to_timestamp(floor(extract(epoch from now()) / l.seconds) * l.seconds);

    insert into public.jira_request_quota as q (bucket, window_start, hits)
    values (l.bucket, v_window, 1)
    on conflict (bucket, window_start) do update set hits = q.hits + 1
    returning q.hits into v_hits;

    if v_hits > l.max_hits then
      return l.bucket;
    end if;
  end loop;

  return null;
end;
$$;

revoke all on function public.take_jira_quota(jsonb) from public, anon, authenticated;
grant execute on function public.take_jira_quota(jsonb) to service_role;
