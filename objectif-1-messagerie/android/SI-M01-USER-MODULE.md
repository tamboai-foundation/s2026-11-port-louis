# SI-M01 User Module: Plain-Language Guide

Status: under review
Branch: feat/si-m01
Last updated: 2026-12-14

## 1. What this module does

The user module keeps a list of people who use the app. For each person, it stores a name and a short bio. The app can search this list by name.

Each person has two identifiers:
- An account ID. The login system provided by Foundation gives it.
- A directory number. The People and Messages screens use it to find the person.

The directory number is separate from the database row number on purpose. If one number served both jobs, the demo users would change whenever the database changed.

## 2. What works today

- The app creates a local database on the phone the first time it starts.
- The app adds six demo users, numbered 1 and 101 to 105. Restarting the app does not add them again.
- Real users receive numbers from 1000 upward, so they never clash with the demo numbers.
- Search returns only the name, bio and directory number. It never returns email addresses.
- Search hides users who have been switched off.
- Two users cannot share the same account ID, and two users cannot share the same directory number. The database refuses the second one.

## 3. What does not work yet

- The People screen still shows the old sample data. It does not read the database.
- Profile changes are not written to the database.
- Logging in does not yet create a database record for the user.
- Messages, calls and videos are not part of this module.
- Deleting an account is not implemented. The login system must provide that first.

Each limit above is deliberate. Each one waits for a decision, or for a feature owned by another team.

## 4. Words used in this guide

- **Database:** the file on the phone where the app stores data.
- **Demo users:** sample people added at the start, so the screens have something to show.
- **Directory number:** the number that identifies a person in the People and Messages screens.
- **Account ID:** the identifier the login system gives each person.
- **Branch:** a separate line of work in Git, the version history tool.
- **Commit:** one saved step in that history.
- **Security review:** a careful reading of the code to find ways it could leak data or be misused.
- **Test build:** a version of the app used for testing, not for users.
- **Mock:** fake data used in place of the real data source.

## 5. How the checks work

The app runs a set of checks in test builds only. Each check creates a temporary record, tests one rule, and then removes the record. The results are written to a file on the phone.

| Check | Rule being tested | Result on the test phone |
|---|---|---|
| Search fields | Search shows only name, bio and directory number | Passes |
| Hidden users | A switched-off user does not appear in search | Passes |
| Real numbers | Two new users get different numbers, both 1000 or more | Passes |
| Duplicate account ID | A second user with the same account ID is refused | No extra record is stored. The app does not report the refusal |
| Duplicate directory number | A second user with the same directory number is refused | No extra record is stored. The app does not report the refusal |

The full raw output is in SECURITY-REVIEW-SI-M01.md.

## 6. Known risks

1. Two saves at the same moment could create two records for one person. The lookup and the save are not one step yet.
2. Email addresses are stored on the phone without encryption.
3. A refused duplicate is not reported to the app, so the app cannot tell the user what happened.
4. The checks add temporary records each time the app starts in a test build. They must be removed before a release build.

## 7. Decisions for mentors

Each question needs a decision. Our suggestion is shown, but the decision belongs to the mentor.

| No. | Question | Options | Our suggestion | Mentor decision |
|---|---|---|---|---|
| 1 | Should email be stored on the phone? | Remove it / keep it until encryption exists | Remove it | |
| 2 | Should search require a logged-in session? | Yes / No | Decide before the People screen is connected | |
| 3 | Should the test checks stay in the branch? | Keep until review ends / remove now | Keep until review ends | |
| 4 | Should dependency upgrades be committed on this branch? | Commit here / separate branch | Separate branch, agreed with the team lead | |

## 8. Where to find the details

- Security review and device evidence: objectif-1-messagerie/android/SECURITY-REVIEW-SI-M01.md
- This guide: objectif-1-messagerie/android/SI-M01-USER-MODULE.md
- Commits on the branch, oldest first: 0bdcaf0, da19dda, ec735c1, 09b2ec7, 3881eea, b1c707a, a0c4e39, 054571a

## 9. Review decision

Reviewer name:
Date:
Decision: [ ] Approve   [ ] Approve with conditions   [ ] Reject
Conditions or comments:
