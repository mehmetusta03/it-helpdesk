# Customer Feedback Report

**Project:** IT Help Desk and Service Request Workflow  
**Status:** Formal customer feedback session not yet conducted

---

## Context

This is an academic project. "Customers" are defined as end users outside the development team who can evaluate the system. A formal customer feedback session with a simulated customer (a classmate, friend, or instructor acting as an end user) has not yet been conducted.

## Internal Observations

The following issues were identified by team members during development and testing. These are **internal findings**, not formal customer feedback:

| # | Issue | Found By | Resolution |
|---|-------|----------|------------|
| 1 | MANAGER role accessible via self-registration | Internal testing | Fixed — every new account is an EMPLOYEE, managers give roles (KAN-37) |
| 2 | Requests can be resolved without explanation | Internal testing | Fixed via TDD — resolution notes now required |
| 3 | No limit on reopening requests | Internal testing | Fixed via TDD — max 3 reopens enforced |
| 4 | Notification ownership not verified | Code review | Fixed — lookup by ID + authenticated user |
| 5 | Reopened requests missing from Kanban board | Internal testing | Fixed — REOPENED column added to board templates |

## Planned Customer Feedback Session

A formal session should include:
- An external person (classmate, friend, or instructor) acting as a simulated customer
- Testing the 6 user requirements, 3 reopen limit, and SLA deadlines
- Recording: date, participants, questions, responses, and decisions
- Product demo with acceptance outcome and open issues documented
- Clear indication that the customer is a "simulated customer"

This document will be updated after the session is conducted.
