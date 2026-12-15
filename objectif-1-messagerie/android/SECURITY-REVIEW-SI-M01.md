# SI-M01 security review: user directory module

**Status:** review in progress. Sign-off pending.
**Branch:** `feat/si-m01`
**Commits reviewed:** `0bdcaf0`, `da19dda`, `ec735c1`, `09b2ec7`

**In scope:**
- `SIModels.kt`: User model (directoryId, isSeed)
- `UserDirectory.kt`: seed, lookup, session upsert, own-profile update, search
- `NGomaTm.kt`: seeding on startup, database version 2
- `MainActivity.kt`: `com.ngoma/users` channel, `searchUsers`

**Out of scope:** dependency upgrades (pubspec, Gradle wrapper, settings), the untracked `docs/` folder, and local backup files.

## Findings

Legend: **Verified by code** means the code was read against the requirement. **Verified on device** means the behaviour was observed on the test phone. **Open** means no mitigation is yet in place or tested.

| ID | Check | Status | Evidence |
|---|---|---|---|
| 1.1 | Search results exclude email | Verified (device) | `keys=[bio, directoryId, name] emailExposed=false` (2026-12-14) |
| 1.2 | Search hides inactive rows | Verified (device) | `inactive visible=0`; probe row removed |
| 1.3 | Raw exception text is not sent to Flutter | Fixed in `09b2ec7` | Build verified; error path device test pending |
| 1.4 | Email stored unencrypted in local database | Open | Decide whether to remove the field, or protect it when TVault is available |
| 2.1 | Profile updates use the native session account ID | Open | Enforce when the profile channel is built |
| 2.2 | `directoryId` is never used for authorization | Verified by code | |
| 2.3 | Seed account IDs cannot be produced by real accounts | Verified by code | Confirm Foundation account ID format |
| 2.4 | Seed rows are never overwritten | Verified on device | 6 rows after first launch, unchanged after restart |
| 2.5 | Real directory IDs cannot collide with seeds | Verified (device) | `ids=[1000, 1001] distinct=true minOk=true`; probe rows removed |
| 3.1 | `accountId` uniqueness enforced | Verified (schema and device) | UNIQUE constraint and index present. Duplicate insert returns 0, raises no exception, and stores nothing. Existing row unchanged. Meaning of return value per observation only (see evidence section) |
| 3.2 | `directoryId` uniqueness enforced | Verified (schema and device) | UNIQUE constraint and index present. Duplicate insert returns 0, raises no exception, and stores nothing. Existing row unchanged. Meaning of return value per observation only (see evidence section) |
| 3.3 | Concurrent session syncs cannot create duplicate rows | Open | Lookup and insert are not in one transaction; serialised write planned |
| 4.1 | Search wildcards (`%`, `_`) in user input | Open | Low risk: no injection path, but results can widen. Escape or document |
| 4.2 | Blank profile names are ignored | Verified by code | |
| 4.3 | Bio length is bounded | Open | No limit set yet |
| 4.4 | `accountId` is required before upsert | Verified by code | |
| 5.1 | Channel rejects unknown methods | Verified by code | `notImplemented()` |
| 5.2 | Data access runs off the UI thread | Verified by code | Confirm `runOnUiThread` path on device |
| 5.3 | Whether search requires a session | Decision pending | Team lead to decide |
| 6.1 | Logs contain no personal data | Open | Exception logging may include row content; review before release |

## Environment limits

Device testing used an itel A6610L. Emulator runs under software OpenGL and showed input-dispatch timeouts across several apps, so emulator results are not used as evidence for responsiveness.

## Sign-off

- Reviewer:
- Date:
- Result: [ ] Pass  [ ] Pass with conditions  [ ] Fail
- Conditions:

## Device evidence, 2026-12-14

Device: itel A6610L. Source: files/ngoma-checks.txt, read with run-as after launch.
Logcat did not show the check output on this device, so the evidence file is the source.

```
1.1 keys=[bio, directoryId, name] emailExposed=false rows=6
1.2 inactive visible=0 expected=0
2.5 ids=[1000, 1001] distinct=true minOk=true
3.1 threw=false rowsBefore=1 rowsAfter=1
3.2 threw=false rowsBefore=1 rowsAfter=1
```

Post-run state: seed rows 1 and 101 to 105 intact (6 rows, isSeed = 1).
sqlite_sequence for the User table reads 15, confirming probe inserts occurred and were removed (AUTOINCREMENT never reuses IDs).

Limitations:
- 3.1 and 3.2 show that no duplicate was stored. They do not show that the database raised an error, because the save() result is not captured. A follow-up should log it.
- 1.3 (error path) is not exercised by these checks.
- The checks run on every launch of a debuggable build. Remove or gate them before release.

## Device evidence, 2026-12-14

Device: itel A6610L. Source: files/ngoma-checks.txt, read with run-as after launch.
Logcat did not show the check output on this device, so the evidence file is the source.

```
1.1 keys=[bio, directoryId, name] emailExposed=false rows=6
1.2 inactive visible=0 expected=0
2.5 ids=[1000, 1001] distinct=true minOk=true
3.1 threw=false rowsBefore=1 rowsAfter=1
3.2 threw=false rowsBefore=1 rowsAfter=1
```

Post-run state: seed rows 1 and 101 to 105 intact (6 rows, isSeed = 1).
sqlite_sequence for the User table reads 15, confirming probe inserts occurred and were removed (AUTOINCREMENT never reuses IDs).

Limitations:
- 3.1 and 3.2 show that no duplicate was stored. They do not show that the database raised an error, because the save() result is not captured. A follow-up should log it.
- 1.3 (error path) is not exercised by these checks.
- The checks run on every launch of a debuggable build. Remove or gate them before release.

## Read operation evidence, 2026-12-14

Operation: read one active directory user by ID (getUser on com.ngoma/users).
Source: files/ngoma-checks.txt, read with run-as after launch. Device: itel A6610L.

```
4.1 read101 found=true keys=[bio, directoryId, name]
4.2 read999999 found=false expected=false
4.3 readInactive found=false expected=false
```

Post-run state: 6 rows, no check: probe rows left behind.

Not tested on device: bad-input rejection (NGOMA_BAD_INPUT). Verified by code reading only,
because nothing in the app calls the channel yet.

## Duplicate-insert evidence, 2026-12-14

Source: files/ngoma-checks.txt and the copied database, read on the test phone.

```
3.1 threw=false error=null rowsBefore=1 rowsAfter=1
3.2 threw=false error=null rowsBefore=1 rowsAfter=1
```

Database after the run: 6 rows. Seed row seed:101 unchanged (name, bio, updatedAt from the seed time, isSeed = 1). No check: rows or directoryId 990002 left behind.

What this shows: the duplicate was not stored, and the existing row was not changed.
What it does not show: how TModeler reports the rejection. save() does not throw here, and its return value is not captured.
Next step (not done): capture the return value of save() on a duplicate, to confirm the mechanism.

## Return value of save(), observed 2026-12-14

Source: files/ngoma-checks.txt on the test phone (itel A6610L).

```
1.2 validInsertReturn=1
3.1 threw=false saveReturn=0 error=null rowsBefore=1 rowsAfter=1
3.2 threw=false saveReturn=0 error=null rowsBefore=1 rowsAfter=1
```

Observation: a valid insert returns 1. A duplicate insert returns 0, raises no exception, and stores nothing.
The existing seed row is unchanged.

Limits: this meaning is inferred from observation. The TModeler documentation reviewed does not define the return value.
The app receives no error on a duplicate, so the app cannot tell the user that the insert was refused.
Confirmation from the TModeler maintainers (contact on tamboai.co) is still needed.
