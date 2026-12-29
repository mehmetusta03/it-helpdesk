# Pull Request Review Records

**Project:** IT Help Desk and Service Request Workflow  
**Repository:** [mehmetusta03/it-helpdesk](https://github.com/mehmetusta03/it-helpdesk)

---

## Review Policy

All feature branches require at least one peer review before merging to `main`. In practice, this policy was enforced starting from PR #6 onward. PRs #1–#5 were merged without formal code review — this gap is documented below.

---

## PR Log

### Merged Without Review (PRs #1–#5)

These PRs were merged by their authors without a separate reviewer. No review comments exist on GitHub.

| PR | Author (GitHub) | Title | Merged | Files Changed |
|----|----------------|-------|--------|---------------|
| #1 | Burakhan7 | Feature/kan 23 profile | 2026-12-16 | 15 |
| #2 | Ensar514 | feat(db): add Flyway migrations and switch ddl-auto to validate | 2026-12-17 | 9 |
| #3 | Burakhan7 | Feature/week5 UI accessibility | 2026-12-25 | 24 |
| #4 | Ensar514 | docs(srs): final SRS v1.0 (KAN-32) | 2026-12-28 | 2 |
| #5 | Ensar514 | docs(deployment): finalize deployment guide | 2026-12-28 | 1 |

**Note:** Branch protection rules (required reviews, CI check) were not enabled on `main` during this period. This is addressed as a process improvement action item.

### Open PRs Awaiting Review (#6–#10)

These PRs are open and have not yet been reviewed or merged.

| PR | Author (GitHub) | Title | Branch | Created |
|----|----------------|-------|--------|---------|
| #6 | Burakhan7 | Week 6: final UI polish, user guide and presentation | feature/week6-final-ui | 2026-12-28 |
| #7 | Ensar514 | docs(process): Kanban flow measures and evidence index | claude/project-thread-2w1h7w | 2026-12-28 |
| #8 | Ensar514 | docs: English documentation and complete SRS | claude/project-thread-6w86c5 | 2026-12-28 |
| #9 | Ensar514 | docs(report): corrected English final report | claude/project-thread-g4q58s | 2026-12-28 |
| #10 | Ensar514 | Enforce workflow rules, access control and first response deadlines (KAN-33 to KAN-38) | claude/project-thread-ddw6oy | 2026-12-28 |

**Action required:** Each PR must be reviewed by a team member other than the author before merging.

---

## Review Statistics

| Metric | Value |
|--------|-------|
| Total PRs | 10 |
| Merged with review | 0 |
| Merged without review | 5 |
| Open, awaiting review | 5 |

## Improvement Action

- Enable branch protection on `main`: require at least 1 approving review and passing CI before merge.
- PRs #6–#10 will be reviewed and merged with proper code review records.
