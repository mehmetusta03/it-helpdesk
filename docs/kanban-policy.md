# Kanban Policy

**Status:** used since 30 December 2026. Until then the board had no limits and no written rules.  
**Board:** [Jira project KAN](https://mehmetustasb.atlassian.net)

## Why Kanban

The course allows Kanban for teams of three to five members, and the topic, a help desk, is itself a flow of requests. The team did not write down its own reasons at the start.

## Columns and Limits

One card is one result that can be reviewed on its own.

| Column | Limit | A card enters when | A card leaves when |
|---|---:|---|---|
| To Do | none | the goal is written | someone starts the work and In Progress has room |
| In Progress | 3 | the work starts | code, tests and documents are ready and the pull request is open |
| In Review | 2 | the pull request names the card | another member approved it, CI is green and it is merged |
| Done | none | the [Definition of Done](definition-of-done.md) is met | it does not leave; a new problem gets a new card |

The limits are set in Jira. The four team members share three places in In Progress, so that someone is free to review.

## Rules

- **Pull:** finish or review the card closest to Done before starting a new one.
- **Move cards when the work moves,** not in batches.
- **Over a limit:** start nothing new until a card has moved on.
- **Paused work** goes back to To Do.
- **Unfinished work** does not go to Done. If something is left out, the card or a new card says so.
- **Every pull request** is approved by a member who did not write it. GitHub enforces this.
- **Old cards** keep their dates and history.

[flow-metrics.md](flow-metrics.md) shows how well this worked.
