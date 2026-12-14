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
| 1.1 | Search results exclude email | Verified by code | Device check of response keys pending |
| 1.2 | Search hides inactive rows | Verified by code | Device test pending |
| 1.3 | Raw exception text is not sent to Flutter | Fixed in `09b2ec7` | Build verified; error path device test pending |
| 1.4 | Email stored unencrypted in local database | Open | Decide whether to remove the field, or protect it when TVault is available |
| 2.1 | Profile updates use the native session account ID | Open | Enforce when the profile channel is built |
| 2.2 | `directoryId` is never used for authorization | Verified by code | |
| 2.3 | Seed account IDs cannot be produced by real accounts | Verified by code | Confirm Foundation account ID format |
| 2.4 | Seed rows are never overwritten | Verified on device | 6 rows after first launch, unchanged after restart |
| 2.5 | Real directory IDs cannot collide with seeds | Verified by code | Device test pending: IDs of two real users are unique and at least 1000 |
| 3.1 | `accountId` uniqueness enforced | Verified (schema) | UNIQUE on column and sqlite_autoindex_..._3. Runtime duplicate-insert rejection still to test |
| 3.2 | `directoryId` uniqueness enforced | Verified (schema) | UNIQUE on column and sqlite_autoindex_..._4. Runtime duplicate-insert rejection still to test |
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