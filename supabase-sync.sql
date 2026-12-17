-- Simulare Managerială · sincronizarea datelor profesorului între dispozitive (laptop, tabletă)
-- Fiecare profesor are o cheie de sincronizare lungă, generată în aplicație; în bază se păstrează doar amprenta ei (SHA-256).

create table if not exists public.sm_sync (
  key_hash text primary key,
  ver int not null default 1,
  state jsonb not null,
  updated_at timestamptz not null default now()
);
alter table public.sm_sync enable row level security;

create or replace function public.sm_sync_get(p_key text) returns jsonb
language sql security definer set search_path = public as $$
  select jsonb_build_object('ver', ver, 'state', state, 'updated_at', updated_at)
  from sm_sync where key_hash = sm_hash(p_key) and length(p_key) >= 20
$$;

-- p_ver = versiunea pe care o știe dispozitivul (0 = prima încărcare); întoarce versiunea nouă sau -1 dacă între timp a salvat alt dispozitiv
create or replace function public.sm_sync_put(p_key text, p_state jsonb, p_ver int, p_force boolean default false) returns int
language plpgsql security definer set search_path = public as $$
declare cur int;
begin
  if length(p_key) < 20 or pg_column_size(p_state) > 5000000 then return -2; end if;
  select ver into cur from sm_sync where key_hash = sm_hash(p_key) for update;
  if cur is null then
    insert into sm_sync(key_hash, ver, state) values (sm_hash(p_key), 1, p_state);
    return 1;
  end if;
  if cur <> p_ver and not p_force then return -1; end if;
  update sm_sync set ver = cur + 1, state = p_state, updated_at = now() where key_hash = sm_hash(p_key);
  return cur + 1;
end $$;

revoke all on function public.sm_sync_get(text) from public;
revoke all on function public.sm_sync_put(text, jsonb, int, boolean) from public;
grant execute on function public.sm_sync_get(text) to anon, authenticated;
grant execute on function public.sm_sync_put(text, jsonb, int, boolean) to anon, authenticated;
