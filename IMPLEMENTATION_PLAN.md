# Implementation plan

Status: in progress. The phase table below is updated as each phase is finished.

## 1. Starting point

The project folder had no application in it: no `package.json`, front end, back end or database. There was no existing functionality to preserve and no stack to follow, so the choices below are ours.

### Constraints

- It has to run on Node 18.16. This rules out Next 14+, Vite 7+, Prisma 6+, React Router 7 and the Tailwind 4 tooling.
- It has to run without a database server or Docker.
- Builds and test runs have to stay light enough for a two-core machine.

## 2. Decisions

| Area | Choice | Reason |
| --- | --- | --- |
| Client | React 18, Vite 6, TypeScript, Tailwind 3 | Fast builds, supported on this Node version |
| Server state | TanStack Query | Caching, optimistic updates and invalidation in one place |
| API | Express 5 | Small, stable, forwards async errors |
| Database | SQLite through better-sqlite3 | Persistent, transactional, no service to install |
| Data model | Drizzle ORM with SQL migrations | Typed queries, reviewable migrations, real foreign keys |
| Search | SQLite FTS5 with the trigram tokenizer | Matches parts of words and ranks results without another service |
| Validation | Zod schemas in `shared/` | One definition for the API and the forms |
| Files | Disk, behind a storage interface | Only metadata goes in the database. Can be replaced with object storage |
| Sign-in | scrypt password hashes, server-side sessions, HttpOnly cookies | No token in browser storage, sessions can be revoked |

Moving to PostgreSQL later means changing the Drizzle dialect and replacing `server/services/search/`. Route handlers and the client are unaffected.

## 3. Phases

| # | Phase | Scope | Status |
| --- | --- | --- | --- |
| 1 | Inspection and foundation | Plan, tooling, data model, migrations | In progress |
| 2 | Application structure | Sign-in, workspaces, roles, app shell, sidebar | Planned |
| 3 | Idea management | Full create, read, update, delete with every field | Planned |
| 4 | Idea lifecycle | Eight statuses, Kanban with persistent drag and drop | Planned |
| 5 | Idea views | Grid, list, table, Kanban, calendar, filters, bulk actions | Planned |
| 6 | Idea workspace | Seven-section detail page with autosave | Planned |
| 7 | Organization | Categories, tags, pillars, topics, collections, campaigns | Planned |
| 8 | Content library | Upload, preview, download, tagging, links to ideas | Planned |
| 9 | Research vault | Records, findings, attachments, two-way links | Planned |
| 10 | Search | Global instant search, filters, saved searches | Planned |
| 11 | Dashboard | Live statistics and distributions | Planned |
| 12 | Calendar | Month, week, day and list with rescheduling | Planned |
| 13 | Productivity | Shortcuts, templates, duplicates, history, exports | Planned |
| 14 | Design | Design tokens, density, responsive layouts | Planned |
| 15 | Technical hardening | Isolation, validation, error handling, headers | Planned |
| 16 | Testing | API, unit and browser tests | Planned |

## 4. Rules for the build

1. Every query is scoped to a workspace that the signed-in user belongs to.
2. Business rules live in services. Route handlers only parse, authorize and respond.
3. A mutation, its activity entry and its search index update share one transaction.
4. Deleting is reversible until the user empties the trash.
5. Statistics always come from a query, never from a constant.
6. A control that does nothing does not ship.
