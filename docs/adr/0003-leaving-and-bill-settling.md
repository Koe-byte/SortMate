# ADR-0003 — Leaving a household and creator-only settling

- **Status:** Accepted
- **Date:** 2026-12-01
- **Deciders:** SortMate group

## Context

Members need a way to leave a shared household, and a bill's settle/reopen action should belong to the person who added it. Two constraints shape the design:

- Deleting a member row outright breaks history. Bills and chores reference member IDs for payer, split and assignee names.
- Reusing the same member row for a new household breaks the old household's history, because `members.id` is also `auth.uid()` and the row must belong to exactly one household.
- The client persists `is_settled` in its outbox, so a server that merely rejects non-creator writes would leave stale rows retrying forever.

## Decision

**Leaving** calls a `security definer` RPC, `leave_household()`:

1. If other active members remain, copy the caller into an archived member row in the same household (`auth_user_id = null`, `left_at` set) and repoint that member's bill payer, split and chore assignee references to the archived row.
2. Delete the caller's auth-linked member row so the same account can create or join a household again.
3. Promote another active member to Leader when the caller was the leader.
4. Delete the household, its bills and its chores when the last active member leaves.

The client removes all Room rows and DataStore preferences only after the RPC succeeds. A cloud member cannot leave while offline.

**Settling** is allowed only for the member who added the bill. The client records `bills.createdByMemberId` and hides the control otherwise. A `before update` trigger compares `auth.uid()` with `coalesce(created_by, paid_by_member_id)` and preserves the old `is_settled` value when another member tries to flip it, so unrelated outbox updates still succeed.

## Consequences

### Positive

- Former roommates keep readable names on historical bills and chores.
- The leaver can rejoin later or create a new household with the same account.
- Old local rows and stale outbox writes cannot change a bill's settle state.
- The same rule is enforced in Room/UI and in Postgres.
- Repointing historical rows runs with a transaction-local silent flag, so leaving does not push a bill-update notification for every shared bill.

### Negative

- A bill whose creator left can no longer be settled or reopened by the remaining household. This follows from "only the creator settles"; the alternative would transfer ownership.
- Archived members are rows without auth access; any future feature that lists "all members" must filter `left_at`.
- Two cleanup paths (archive and delete) add server-side logic that needs SQL tests when a database test harness exists.

## Alternatives considered

1. **Keep the member row with `left_at` and reuse it** — rejected: `members.id = auth.uid()` cannot belong to two households, and moving it would hide the old household's history.
2. **Delete the member row and leave bill references dangling** — rejected: `bills.paid_by_member_id` is `on delete restrict`, and names would disappear.
3. **Reject unauthorized settle writes** — rejected: the outbox would retry forever instead of converging.
4. **Let any active member settle** — rejected: the product asks for creator control.
