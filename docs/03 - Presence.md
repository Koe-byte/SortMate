# Home and campus presence

Save the **home** boundary while at home and the **campus** boundary on campus. Coordinates are shared household settings; each phone needs its own precise location permission and, on Android 10+, **Allow all the time** to register them. With either permission missing, manual presence still works.

Under **Home location** or **Campus location**, check **Automatic status on this phone**. If access is missing, tap **Set up location access** (Android 10 shows a permission dialog; on Android 11+ choose **Permissions → Location** in app settings). Returning to Household re-checks the grant. A second phone picks up changes to shared locations once they sync.

Pick the **detection area** on each card: 100 m, 300 m, or 1 km. A single building suits 100 m; a campus that spans several buildings usually needs 300 m or more. A fixed 100 m circle is often too small to ever fire while you walk between classes.

Turning the automatic status switch off affects only this phone and stays off after reboot. Turn it back on to reuse the saved spot. Under **Edit shared location** you can change the distance, use your current location instead, or **Remove location for everyone** after confirmation.

The phone can receive geofence events while SortMate is in the background. SortMate restores saved fences on cold start, after an app update or reboot, and tries to restore them if Play Services reports `GEOFENCE_NOT_AVAILABLE`. After **Force stop**, open the app once to resume detection.

On startup the app also takes one fresh fix and reconciles the badge, so a boundary saved while standing outside its circle does not leave a stale status until the next crossing. A fix older than two minutes, or worse than 150 m, is ignored.

`PresenceResolver` receives the current badge and the areas named by Play Services. A campus entry sets *On campus*. A delayed home exit then leaves *On campus* intact. If both areas enter in one event, home wins. One badge does not remember two simultaneously occupied areas: when walking out of an overlap it cannot infer a boundary that did not report an event. Use distinct centers for a field trial.

**Household → Set my status** changes your badge manually. Those buttons do not demonstrate GPS latency. [[EVALUATION]] times a physical crossing to the first badge draw. See [[0002-campus-geofencing|ADR-0002]] for the state rules.
