# Implementation plan

Content Vault is a desktop application for capturing, organizing, researching and developing content ideas. This file records what is being built, in what order, and what is done. [ARCHITECTURE.md](ARCHITECTURE.md) explains how the code fits together and [DATABASE_SCHEMA.md](DATABASE_SCHEMA.md) describes the stored data.

## Starting point

The repository was empty. An early web version was started and then dropped in favour of a Java Swing desktop application with the FlatLaf look and feel, so nothing had to be migrated.

## Decisions

| Topic | Choice | Reason |
| --- | --- | --- |
| Interface | Java 17, Swing, FlatLaf | Runs on Windows, macOS and Linux with nothing to install but Java |
| Build | ANT, NetBeans project layout | Opens in NetBeans as it is, and works from the command line |
| Storage | SQLite file, plus a folder for uploaded files | No server to set up. Files stay out of the database |
| Structure | Model, view, controller | Screens never touch the database, and the rules can be tested without a window |
| In memory | The open workspace is loaded once, and every change is written straight to the database | Lists, filters and search respond at once |
| Libraries | FlatLaf, Inter font, JSVG, SQLite driver, JUnit | Kept in `lib/` so that a fresh copy builds offline |

The parts of the original brief that only apply to web applications, such as API services and phone layouts, are covered by controllers and resizable windows instead.

## Phases

| Phase | Contents | Status |
| --- | --- | --- |
| 1. Foundation | Project, database schema, data access, accounts and workspaces | Done |
| 2. Business rules | Ideas, organization, library, research, calendar, search, dashboard, trash and export controllers, with tests | Done |
| 3. Shell | Theme, sign-in window, main window, sidebar, navigation, shortcuts, notifications | Done |
| 4. Ideas | Quick capture, inbox, all five idea views, filters, bulk actions, idea workspace | Done |
| 5. Organization | Categories, tags, pillars, topics, collections, campaigns | Done |
| 6. Library and research | Files, previews, links to ideas in both directions | Done |
| 7. Overview | Home, dashboard, calendar, global search | Done |
| 8. Finish | Archive, trash, settings, export, full test pass, documentation | Done |

A phase is finished when its features work against the real database and its tests pass.

All phases are done. The full suite of 198 tests covers the rules, storage, failed saves, and the main window operated with simulated mouse and keyboard input.

## Possible next steps

- Previews for PDF, video and audio inside the program
- A way to import a JSON export
- An upgrade step for the database, needed as soon as the schema changes
- A faster duplicate check for very large vaults
