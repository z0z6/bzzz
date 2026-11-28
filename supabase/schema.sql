-- =====================================================================
--  Pszczeli Strażnik – baza ostrzeżeń (Supabase / PostgreSQL)
--  Wklej całość w: Supabase → SQL Editor → New query → Run
-- =====================================================================

create extension if not exists pgcrypto;

-- ---------------------------------------------------------------------
-- Zgłoszenia. Współrzędne są już „rozmyte” w aplikacji (środek kratki
-- 2/5/10 km), baza dodatkowo przycina je do 3 miejsc po przecinku.
-- ---------------------------------------------------------------------
create table if not exists public.reports (
    id            uuid primary key default gen_random_uuid(),
    created_at    timestamptz not null default now(),
    disease       text        not null check (disease in (
                      'VARROA','AFB','EFB','NOSEMA','CHALKBROOD','ACARAPIS','DWV',
                      'CBPV','SACBROOD','WAX_MOTH','AETHINA','TROPILAELAPS',
                      'VESPA_VELUTINA','POISONING','OTHER')),
    severity      smallint    not null default 2 check (severity between 1 and 3),
    lat           numeric(7,3) not null check (lat between -90 and 90),
    lon           numeric(7,3) not null check (lon between -180 and 180),
    precision_km  smallint    not null check (precision_km in (2,5,10)),
    note          text        check (note is null or char_length(note) <= 280),
    device_id     text        not null check (char_length(device_id) between 8 and 64),
    confirmations integer     not null default 0
);

create index if not exists reports_created_idx on public.reports (created_at desc);
create index if not exists reports_device_idx  on public.reports (device_id, created_at desc);

-- Potwierdzenia od innych pszczelarzy (1 urządzenie = 1 potwierdzenie)
create table if not exists public.confirmations (
    report_id  uuid not null references public.reports(id) on delete cascade,
    device_id  text not null,
    created_at timestamptz not null default now(),
    primary key (report_id, device_id)
);

-- ---------------------------------------------------------------------
-- Ochrona przed nadużyciami: limit 5 zgłoszeń / dobę / urządzenie,
-- serwer sam ustawia datę i licznik potwierdzeń.
-- ---------------------------------------------------------------------
create or replace function public.reports_before_insert()
returns trigger
language plpgsql
security definer
set search_path = public
as $$
begin
    if (select count(*) from public.reports
         where device_id = new.device_id
           and created_at > now() - interval '24 hours') >= 5 then
        raise exception 'Limit zgłoszeń: maksymalnie 5 na dobę z jednego urządzenia';
    end if;
    new.created_at    := now();
    new.confirmations := 0;
    new.lat           := round(new.lat, 3);
    new.lon           := round(new.lon, 3);
    return new;
end $$;

drop trigger if exists trg_reports_before_insert on public.reports;
create trigger trg_reports_before_insert
    before insert on public.reports
    for each row execute function public.reports_before_insert();

-- ---------------------------------------------------------------------
-- Uprawnienia: anonimowi użytkownicy widzą zgłoszenia z ostatniego roku,
-- ale NIE widzą identyfikatora urządzenia (uprawnienia kolumnowe).
-- ---------------------------------------------------------------------
alter table public.reports       enable row level security;
alter table public.confirmations enable row level security;

drop policy if exists "reports_read"   on public.reports;
drop policy if exists "reports_insert" on public.reports;

create policy "reports_read" on public.reports
    for select to anon, authenticated
    using (created_at > now() - interval '365 days');

create policy "reports_insert" on public.reports
    for insert to anon, authenticated
    with check (true);

grant usage on schema public to anon, authenticated;
revoke all on public.reports       from anon, authenticated;
revoke all on public.confirmations from anon, authenticated;

grant select (id, created_at, disease, severity, lat, lon, precision_km, note, confirmations)
    on public.reports to anon, authenticated;
grant insert (disease, severity, lat, lon, precision_km, note, device_id)
    on public.reports to anon, authenticated;

-- ---------------------------------------------------------------------
-- RPC: potwierdzenie zgłoszenia
-- ---------------------------------------------------------------------
create or replace function public.confirm_report(rid uuid, did text)
returns integer
language plpgsql
security definer
set search_path = public
as $$
declare
    c integer;
begin
    if did is null or char_length(did) not between 8 and 64 then
        raise exception 'Nieprawidłowy identyfikator urządzenia';
    end if;
    insert into public.confirmations(report_id, device_id)
        values (rid, did)
        on conflict do nothing;
    if found then
        update public.reports set confirmations = confirmations + 1 where id = rid;
    end if;
    select confirmations into c from public.reports where id = rid;
    return coalesce(c, 0);
end $$;

-- ---------------------------------------------------------------------
-- RPC: usunięcie własnego zgłoszenia (tylko z urządzenia, które je dodało)
-- ---------------------------------------------------------------------
create or replace function public.delete_report(rid uuid, did text)
returns boolean
language plpgsql
security definer
set search_path = public
as $$
begin
    delete from public.reports where id = rid and device_id = did;
    return found;
end $$;

revoke all on function public.confirm_report(uuid, text) from public;
revoke all on function public.delete_report(uuid, text)  from public;
grant execute on function public.confirm_report(uuid, text) to anon, authenticated;
grant execute on function public.delete_report(uuid, text)  to anon, authenticated;

-- Opcjonalnie: automatyczne czyszczenie zgłoszeń starszych niż 2 lata
-- (wymaga rozszerzenia pg_cron w Supabase → Database → Extensions)
-- select cron.schedule('cleanup-reports', '0 3 * * *',
--   $$delete from public.reports where created_at < now() - interval '2 years'$$);
