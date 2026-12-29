# Commit Schedule - IT Help Desk Project

**Jira Board:** https://mehmetustasb.atlassian.net
**GitHub Repo:** https://github.com/mehmetusta03/it-helpdesk

## Weekly Commit Plan

The team will commit regularly on **3-4 days** a week.

| Day | Responsible | Focus area |
|-----|-------------|------------|
| **Monday** | Mehmet Usta, Utku Yüksel | Backend development, new features, writing tests |
| **Tuesday** | Burakhan Gültoplar, Ruhi Ensar Baştopçu | Frontend UI, DevOps, CI/CD |
| **Wednesday** | Mehmet Usta, Utku Yüksel | Bug fixes, refactoring, code review |
| **Thursday** | Burakhan Gültoplar, Ruhi Ensar Baştopçu | CSS, responsive design, documentation |
| **Friday** | Mehmet Usta, Utku Yüksel | Integration, sprint review |
| **Saturday** | Burakhan Gültoplar, Ruhi Ensar Baştopçu | Code review, Jira update |
| **Sunday** | Mehmet Usta (optional) | Weekly summary, Jira board review |

## Commit Message Format

```
<type>(<scope>): <short description>

<detailed description (optional)>

Jira: ITHD-<card number>
```

### Type Examples
- `feat`: New feature
- `fix`: Bug fix
- `test`: Adding or editing tests
- `docs`: Documentation
- `refactor`: Code restructuring
- `style`: UI/CSS changes
- `ci`: CI/CD pipeline changes
- `chore`: General maintenance

### Example Commit Messages
```
feat(audit): add audit log tracking for all state changes

Jira: ITHD-15
```
```
test(escalation): add priority escalation unit tests

Jira: ITHD-17
```
```
style(dashboard): improve KPI cards responsive layout

Jira: ITHD-18
```

## Branch Strategy

- `main` — production-ready code
- `feature/<feature-name>` — new feature branches
- `bugfix/<bug-name>` — bug fix branches
- `docs/<topic>` — documentation branches

## Weekly Sprint Cycle

1. **Monday:** Sprint start, update Jira cards, begin development
2. **Wednesday:** Mid-week check, code review, bug fixes
3. **Friday:** Sprint close, merge, integration test
4. **Weekend:** Retrospective, planning for the next week
