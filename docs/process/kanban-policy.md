# Kanban Policy

**Status:** proposed on 28 December 2026. It becomes the team's policy when all four members agree. Date of agreement: ____

The planned limits come from the [setup guide](../jira-setup-guide.md). They were never switched on in Jira, and the board has four columns instead of the six in that guide. This policy uses the four columns that exist.

## Why Kanban

The team has four members, which fits the course range of three to five for Kanban. The topic, a help desk, is itself a flow of requests, and the course guide calls it suitable for Kanban flow analysis. The team's own reason for its choice at the start is not recorded: ____

## Work items and workflow

One card is one result that can be reviewed and tested on its own. Work starts when a card enters In Progress and ends when it enters Done.

| Column | Limit | A card may enter when | A card may leave when |
|---|---:|---|---|
| To Do | none | it has a goal in English | it has acceptance criteria and an owner, and In Progress has room |
| In Progress | 3 | its owner starts the work that day | the code, tests and documents are ready and a pull request is open |
| In Review | 2 | the pull request names the card and CI has started | another member approved it, CI is green and it is merged |
| Done | none | the Definition of Done is met | it does not leave; a new problem gets a new card |

TDD happens inside In Progress. There is no separate testing column.

## Rules

- **Pull:** finish the card closest to Done before starting a new one.
- **Move cards on the day the work moves.** Do not move them in batches.
- **Blocked work** stays in its column with the label `blocked` and a comment that gives the reason, the date and who can unblock it. It still counts towards the limit.
- **Breach of a limit:** do not start new work. The person who caused it writes the reason on the card.
- **Unfinished work** is not moved to Done. If a card is split, the new card says what is still missing.
- **Every pull request** gets a review from a member who did not write it. For work done in a pair, a third member reviews it.
- **Emergency fixes** may be merged first. The pull request says why, and another member reviews it within one day.
- **Old cards** keep their status, dates, assignees and history.

## Definition of Done

- [ ] Every acceptance criterion on the card is met.
- [ ] New behavior has tests, and all tests pass.
- [ ] For a core business rule, the failing test was committed before the fix.
- [ ] Another member reviewed the pull request.
- [ ] CI is green on the merged commit.
- [ ] The SRS, change log and guides are updated if the behavior changed.
- [ ] No known critical defect prevents the intended use.

Done means the change is on `main`. A release needs the extra steps in [release-steps.md](release-steps.md).

## Settings for the administrators

Only an administrator can change these settings. The board administrator is Mehmet Usta, who also owns the repository.

**Jira WIP limits** ([Atlassian guide](https://support.atlassian.com/jira-software-cloud/docs/manage-columns-with-multiple-statuses-in-a-team-managed-project/))

1. Open the KAN board and go to its **Columns and statuses** settings.
2. Hover over **In Progress** and select **Edit column**.
3. Set the maximum number of work items to **3** and save.
4. Do the same for **In Review** with **2**.
5. Write the date on KAN-43. It is the start of the "after" period for improvement 4.

**GitHub branch protection** ([GitHub guide](https://docs.github.com/en/repositories/configuring-branches-and-merges-in-your-repository/managing-protected-branches/managing-a-branch-protection-rule))

1. In the repository, open **Settings**, then **Branches**.
2. Add a classic branch protection rule for `main`.
3. Require a pull request with **1** approval.
4. Require the status checks **Build, Test & Coverage** and **Docker Image Build Check**.
5. Save, and write the date on KAN-44.
