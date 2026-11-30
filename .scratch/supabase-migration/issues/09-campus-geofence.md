# T9 — Campus geofence

**Status:** done-code, device-pending
**Blocked by:** T5

## Delivered

- `HouseholdEntity` campus fields.
- Room schema v2 migration and committed `2.json`.
- `GeofenceManager` registers `sortmate-home` and `sortmate-campus`.
- `PresenceResolver` pure state machine with unit tests.
- Receiver resolves triggering IDs against current status.
- Household UI has separate Home and Campus cards + Home/Campus/Away demo buttons.
- `LocationPermissions` centralises the fine/background checks.
- Background location is now actually obtainable: Android 10 uses the runtime dialog, Android 11+ opens the app's location page, and the screen re-checks the grant on resume. A persistent "Automatic detection is off" banner appears on every saved card without the grant.
- `GeofenceCoordinator` restores saved fences on cold start, after `MY_PACKAGE_REPLACED`, after boot, and after `GEOFENCE_NOT_AVAILABLE`.
- Saving or resizing a boundary reconciles presence from the current fix; app start does the same, so a stale badge does not wait for the next crossing.
- Detection-area presets (100 m / 300 m / 1 km) with immediate re-registration.
- `Clear saved boundary` deletes the shared center, distinct from local-only `Remove`.
- Tests cover single-fix resolution, overlapping circles, retrying a failed registration, removing and refreshing the same center for either area, and applying late or cleared centers.

## Remaining

Physical walk test on a real device:

1. In Household, save campus while standing on campus, grant precise location, then grant **Allow all the time**. Check the card says this phone is watching the boundary and the badge shows *On campus*.
2. Press Home to background the app, then walk outside both circles. Expect *Away* on the observing phone.
3. Walk back in. Expect *On campus*.
4. Reboot. Without opening SortMate, cross the boundary again and confirm an event still arrives (boot restore).
5. Install an updated build over the old one, then repeat step 3 (`MY_PACKAGE_REPLACED` + cold-start restore).
6. For each boundary, tap **Remove** on one phone, then **Refresh** without moving the saved center. Background the app and repeat the enter/exit test. Repeat with **Update location** at a different spot.
7. Force-stop, then **reopen** SortMate before testing the next crossing. Android won't deliver crossings while the app is force-stopped.
8. Confirm the other device receives the badge via Realtime. Change a center on one phone and verify the second phone starts watching the new circle without a restart.

Also verify on Android 10 specifically, since it uses the runtime dialog rather than the settings page.
