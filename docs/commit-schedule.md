# Commit Schedule — IT Help Desk Project

**Jira Board:** https://mehmetustasb.atlassian.net
**GitHub Repo:** https://github.com/mehmetusta03/it-helpdesk

> This is the plan from Week 2. The real commits followed it only in part; the Git history shows them.

## Weekly Commit Plan

As a team, commits are made on **3–4 days** per week on a regular basis.

| Day | Responsible | Focus Area |
|-----|-------------|------------|
| **Monday** | Mehmet Usta, Utku Yüksel | Backend development, new features, test writing |
| **Tuesday** | Burakhan Gültoplar, Ruhi Ensar Baştopçu | Frontend UI, DevOps, CI/CD |
| **Wednesday** | Mehmet Usta, Utku Yüksel | Bug fix, refactoring, code review |
| **Thursday** | Burakhan Gültoplar, Ruhi Ensar Baştopçu | CSS, responsive design, documentation |
| **Friday** | Mehmet Usta, Utku Yüksel | Integration, sprint review |
| **Saturday** | Burakhan Gültoplar, Ruhi Ensar Baştopçu | Code review, Jira update |
| **Sunday** | Mehmet Usta (optional) | Weekly summary, Jira board review |

## Commit Message Format

```
<type>(<scope>): <short description>

<detailed description (optional)>

Jira: KAN-<card number>
```

### Type Examples
- `feat`: New feature
- `fix`: Bug fix
- `test`: Adding/updating tests
- `docs`: Documentation
- `refactor`: Code refactoring
- `style`: UI/CSS changes
- `ci`: CI/CD pipeline changes
- `chore`: General maintenance

### Sample Commit Messages
```
feat(audit): add audit log tracking for all state changes

Jira: KAN-15
```
```
test(escalation): add priority escalation unit tests

Jira: KAN-17
```
```
style(dashboard): improve KPI cards responsive layout

Jira: KAN-18
```

## Branch Strategy

- `main` — production-ready code
- `feature/<feature-name>` — new feature branches
- `bugfix/<bug-name>` — bug fix branches
- `docs/<topic>` — documentation branches

## Weekly Sprint Cycle

1. **Monday:** Sprint start, update Jira cards, begin development
2. **Wednesday:** Mid-week check, code review, bug fix
3. **Friday:** Sprint close, merge, integration testing
4. **Weekend:** Retrospective, next week planning
