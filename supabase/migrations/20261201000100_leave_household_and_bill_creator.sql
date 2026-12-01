-- Leaving a household keeps history: bills and chores move to an archived
-- member row with no auth identity, while the caller's real row is removed so
-- they can create or join a household again.
alter table public.members add column if not exists left_at timestamptz;
alter table public.members alter column auth_user_id drop not null;

comment on table public.members is
    'A person in a household. Active rows have id = auth.uid(); archived history rows have auth_user_id null and left_at set.';
comment on column public.members.left_at is
    'When the person left the household. Archived rows remain for bill and chore history.';

create or replace function public.is_household_member(hid uuid)
returns boolean
language sql
stable
security definer
set search_path = public
as $$
    select exists (
        select 1
        from public.members
        where household_id = hid
          and auth_user_id = auth.uid()
          and left_at is null
    );
$$;

revoke all on function public.is_household_member(uuid) from public, anon;
grant execute on function public.is_household_member(uuid) to authenticated;

-- Rejoining clears the previous departure instead of failing on the unique
-- auth_user_id row.
create or replace function public.join_household(
    p_join_code text,
    p_display_name text
)
returns jsonb
language plpgsql
security definer
set search_path = public
as $$
declare
    v_uid uuid := auth.uid();
    v_household public.households;
    v_member public.members;
begin
    if v_uid is null then
        raise exception 'Sign in before joining a household.'
            using errcode = '28000';
    end if;

    select *
    into v_household
    from public.households
    where join_code = upper(btrim(p_join_code));

    if not found then
        raise exception 'No household found for that code.'
            using errcode = 'P0002';
    end if;

    insert into public.members (
        id, household_id, auth_user_id, name, role, status
    )
    values (
        v_uid, v_household.id, v_uid, btrim(p_display_name), 'Roommate', 'HOME'
    )
    on conflict (auth_user_id) do update
        set household_id = excluded.household_id,
            name = excluded.name,
            status = excluded.status,
            role = case when members.left_at is null
                then members.role
                else 'Roommate'
            end,
            left_at = null,
            updated_at = now()
    returning * into v_member;

    return jsonb_build_object(
        'household', to_jsonb(v_household),
        'member', to_jsonb(v_member)
    );
end;
$$;

revoke all on function public.join_household(text, text) from public, anon;
grant execute on function public.join_household(text, text) to authenticated;

-- Called by the signing-in member. The last member to leave removes the now-
-- empty household. Otherwise, bills and chores keep pointing at an archived
-- member row so roommates still see who paid or was assigned.
create or replace function public.leave_household()
returns jsonb
language plpgsql
security definer
set search_path = public
as $$
declare
    v_uid uuid := auth.uid();
    v_member public.members;
    v_active_count integer;
    v_archive_id uuid;
    v_has_history boolean;
begin
    if v_uid is null then
        raise exception 'Sign in before leaving a household.'
            using errcode = '28000';
    end if;

    -- Repointing history is bookkeeping, not an event roommates need a push
    -- for. The flag is transaction-local.
    perform set_config('sortmate.silent', 'on', true);

    select *
    into v_member
    from public.members
    where auth_user_id = v_uid
      and left_at is null
    for update;

    if not found then
        -- Already left (for example from another device). Treat it as success
        -- so the caller can still clear its stale local session.
        return jsonb_build_object('household_id', null, 'left', true);
    end if;

    -- Serialize concurrent leaves in the same household.
    perform 1
    from public.households
    where id = v_member.household_id
    for update;

    select count(*)
    into v_active_count
    from public.members
    where household_id = v_member.household_id
      and left_at is null
      and id <> v_member.id;

    if v_active_count = 0 then
        -- Delete data explicitly so the member FK restrict never races a
        -- household cascade when the last member leaves.
        delete from public.bills where household_id = v_member.household_id;
        delete from public.chores where household_id = v_member.household_id;
        delete from public.households where id = v_member.household_id;
    else
        select exists (
            select 1
            from public.bills b
            where b.household_id = v_member.household_id
              and (
                  b.paid_by_member_id = v_member.id
                  or v_member.id = any(b.split_among_member_ids)
              )
        ) or exists (
            select 1
            from public.chores c
            where c.household_id = v_member.household_id
              and c.assigned_member_id = v_member.id
        )
        into v_has_history;

        if v_has_history then
            v_archive_id := gen_random_uuid();

            insert into public.members (
                id, household_id, auth_user_id, name, role, status,
                fcm_token, left_at
            )
            values (
                v_archive_id, v_member.household_id, null, v_member.name,
                v_member.role, 'AWAY', null, now()
            );

            update public.bills
            set paid_by_member_id = v_archive_id
            where household_id = v_member.household_id
              and paid_by_member_id = v_member.id;

            update public.bills
            set split_among_member_ids =
                array_replace(split_among_member_ids, v_member.id, v_archive_id)
            where household_id = v_member.household_id
              and v_member.id = any(split_among_member_ids);

            update public.chores
            set assigned_member_id = v_archive_id
            where household_id = v_member.household_id
              and assigned_member_id = v_member.id;
        end if;

        delete from public.members where id = v_member.id;

        if position('Leader' in coalesce(v_member.role, '')) > 0 then
            update public.members
            set role = 'Leader',
                updated_at = now()
            where id = (
                select id
                from public.members
                where household_id = v_member.household_id
                  and left_at is null
                order by created_at asc
                limit 1
            );
        end if;
    end if;

    return jsonb_build_object(
        'household_id', v_member.household_id,
        'left', true
    );
end;
$$;

revoke all on function public.leave_household() from public, anon;
grant execute on function public.leave_household() to authenticated;

-- Bookkeeping updates made while leaving should not fire roommate pushes.
create or replace function public.enqueue_household_webhook()
returns trigger
language plpgsql
security definer
set search_path = public, net
as $$
declare
    v_secret text;
    v_url text;
    v_payload jsonb;
begin
    if coalesce(current_setting('sortmate.silent', true), '') = 'on' then
        return new;
    end if;

    select value into v_secret from public.app_config where key = 'webhook_secret';
    select value into v_url from public.app_config where key = 'webhook_url';

    if v_secret is null or v_url is null then
        return new;
    end if;

    v_payload := jsonb_build_object(
        'table', tg_table_name,
        'record', to_jsonb(new),
        'old_record', case when tg_op = 'UPDATE' then to_jsonb(old) else null end
    );

    perform net.http_post(
        url := v_url,
        headers := jsonb_build_object(
            'Content-Type', 'application/json',
            'x-webhook-secret', v_secret
        ),
        body := v_payload,
        timeout_milliseconds := 5000
    );

    return new;
end;
$$;

revoke all on function public.enqueue_household_webhook() from public, anon, authenticated;

-- A bill's settle/reopen state belongs to its creator. Other members can still
-- update unrelated columns (for example a soft delete), but their attempt to
-- flip is_settled is ignored so stale outbox rows cannot reopen a bill.
create or replace function public.enforce_bill_creator_settle()
returns trigger
language plpgsql
security invoker
set search_path = public
as $$
begin
    if new.is_settled is distinct from old.is_settled
       and auth.uid() is not null
       and auth.uid() is distinct from coalesce(old.created_by, old.paid_by_member_id) then
        new.is_settled := old.is_settled;
    end if;

    return new;
end;
$$;

drop trigger if exists bills_enforce_creator_settle on public.bills;
create trigger bills_enforce_creator_settle
    before update on public.bills
    for each row execute function public.enforce_bill_creator_settle();
