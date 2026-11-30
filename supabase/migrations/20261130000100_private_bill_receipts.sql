-- receipt_uri in older clients was a device-local filename, not a shared image.
alter table public.bills add column receipt_object_path text
    check (receipt_object_path = household_id::text || '/' || id::text || '.jpg');

-- Receipt ownership relies on the creator recorded by the audit trigger.
-- Keep the bill columns used by both current and pre-receipt clients writable.
revoke insert, update on public.bills from authenticated;
grant insert (id, household_id, title, merchant, total_cents, paid_by_member_id,
    split_among_member_ids, split_type, due_at, receipt_uri, ocr_confidence,
    is_settled, is_deleted),
    update (id, household_id, title, merchant, total_cents, paid_by_member_id,
    split_among_member_ids, split_type, due_at, receipt_uri, ocr_confidence,
    is_settled, is_deleted, receipt_object_path)
    on public.bills to authenticated;

insert into storage.buckets (id, name, public, file_size_limit, allowed_mime_types)
values ('bill-receipts', 'bill-receipts', false, 10485760, array['image/jpeg']);

-- The bill is synced before the photo. Bill SELECT policies restrict this
-- subquery to the viewer's household; soft-deleting the bill revokes access.
create policy "Housemates can read bill photos" on storage.objects
for select to authenticated using (
    bucket_id = 'bill-receipts' and exists (
        select 1 from public.bills b where not b.is_deleted
          and storage.objects.name = b.household_id::text || '/' || b.id::text || '.jpg'
    )
);

create policy "Bill creators can attach receipts" on storage.objects
for insert to authenticated with check (
    bucket_id = 'bill-receipts' and exists (
        select 1 from public.bills b where not b.is_deleted and b.created_by = (select auth.uid())
          and storage.objects.name = b.household_id::text || '/' || b.id::text || '.jpg'
    )
);

create policy "Uploaders can retry bill photos" on storage.objects
for update to authenticated using (
    bucket_id = 'bill-receipts' and owner_id = (select auth.uid())::text
) with check (
    bucket_id = 'bill-receipts' and owner_id = (select auth.uid())::text and exists (
        select 1 from public.bills b where not b.is_deleted and b.created_by = (select auth.uid())
          and storage.objects.name = b.household_id::text || '/' || b.id::text || '.jpg'
    )
);
