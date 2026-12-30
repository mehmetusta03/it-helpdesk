# Independent Setup and Rollback

**Date:** 30 December 2026  
**Jira:** KAN-47

## 1. README Tried by a Person outside the Team

| Field | Value |
|---|---|
| **Who** | A friend of Mehmet who is not in the team |
| **Computer** | Mehmet's Windows computer. Docker and the project had been used there before. |
| **Instructions** | Quick Start in the [README](../README.md) |
| **Time** | About 15 minutes |
| **Result** | The application ran. The person signed in as `ahmet.yilmaz` and filled in the form for a new request. |
| **Problems** | None reported |
| **Comment** | The interface is simple and good. |

**What this shows:** a person who did not know the project could follow the steps.  
**What it does not show:** that the installation works on a computer that has never run the project.

## 2. Installation on a Computer without Docker

| Field | Value |
|---|---|
| **Who** | Ruhi Ensar Baştopçu, who also wrote the deployment guide. Claude carried out the installation for him. |
| **Computer** | Ensar's Windows 11 computer. Docker was newly installed for the project. |
| **Time** | About 2 hours in total, with breaks |
| **Result** | The application started. |
| **Not recorded** | The exact date, the steps, the problems and the terminal output |

**What this shows:** the project can be set up on a Windows computer that did not have Docker before.

**Still open:** an installation by hand, on a new computer, by someone who did not write the guide. The rollback test below installs the product on an empty Linux machine, but automatically.

## 3. Upgrade and Rollback

**Question:** can we go back to the old version if a new version causes problems?

The steps of the [deployment guide](deployment.md), sections 12 and 13, were run on an empty Linux machine in [GitHub Actions](https://github.com/mehmetusta03/it-helpdesk/actions/runs/52818292555), with `deploy.sh --dev` and PostgreSQL.

- **Old version:** `756b504` (29 December, migrations V1 and V2)
- **New version:** `e2d8d27` (30 December, migrations V1 to V5)

| Step | Request from before the backup | Request from after the backup | Audit log page |
|---|---|---|---|
| 1. Install the old version, create a request, take a backup | Works | – | Works |
| 2. Upgrade, change the priority, create a second request | Works | Works | Works |
| 3. Go back **without** restoring the backup | **Does not open** | Works | **Does not open** |
| 4. Restore the backup | Works | Lost, as expected | Works |
| 5. Upgrade again | Works | – | Works |

**What we learned:** step 3 is dangerous because it looks successful. The deploy script reported no error and signing in worked, but the old version does not know entries that the new version wrote
(`No enum constant ... AuditAction.PRIORITY_CHANGED`). The guide now says that the backup must be restored whenever migrations were added.

**Second finding:** the first attempt used the tag `v1.0.0`. It cannot be built, because its test files do not compile (DEF-08). Release v1.0.1 will replace it.

**Not tested:** the PowerShell script and the production settings. Claude wrote and ran the test for Mehmet.
