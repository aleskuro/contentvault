# Database schema

The data is in one SQLite file, `vault.db`. The tables are created from [schema.sql](src/com/contentvault/data/schema.sql), which is the exact definition. This page explains it for developers.

## Conventions

- Every main table has a numeric `id`, `created_at` and `updated_at`.
- Dates and times are ISO text, such as `2027-03-15`. Choices such as a status are stored by name.
- Short lists, such as talking points, are one text with a line per entry.
- Ideas, resources and research with a `deleted_at` value are in the trash.
- Foreign keys are switched on. Deleting a workspace deletes everything in it.

## Tables

| Table | Holds | Belongs to |
| --- | --- | --- |
| `users` | Accounts with a password hash | |
| `workspaces` | Workspaces and the counter for idea numbers | |
| `workspace_members` | Who may use a workspace, as `OWNER`, `EDITOR` or `VIEWER` | user, workspace |
| `ideas` | Ideas with all their texts, dates, status and board position | workspace, category |
| `categories`, `tags`, `content_pillars`, `collections`, `campaigns` | Labels. Names are unique in a workspace | workspace |
| `topics` | Topics. Subtopics have a `parent_id` | workspace, topic |
| `resources` | Library items | workspace |
| `research_records` | Sources and findings | workspace |
| `attachments` | Name and size of an uploaded file. The file itself is in the data folder | one resource or one research record |
| `content_drafts` | Saved versions of a hook, outline, script or caption | idea |
| `idea_templates` | Starting points for new ideas | workspace |
| `calendar_entries` | Entries besides an idea's own dates | workspace, optionally an idea |
| `activity_logs` | History. It keeps the title, so it stays readable after a deletion | workspace, user |
| `saved_views` | Saved filters and searches | workspace, user |
| `recent_views` | When someone last opened an idea | user, idea |
| `settings` | Settings such as the theme | |

## Many-to-many links

| Table | Connects |
| --- | --- |
| `idea_tags`, `idea_pillars`, `idea_topics`, `idea_campaigns` | Ideas and labels |
| `idea_resources`, `idea_research` | Ideas and what they use |
| `idea_links` | Related ideas. The smaller ID comes first, so a pair is stored once |
| `collection_ideas`, `collection_resources` | Collections and their contents, in order |
| `resource_tags`, `research_tags` | Tags on library items and research |

Deleting either side removes the link. Deleting a category leaves its ideas without one.

## Changing the schema

`PRAGMA user_version` holds the schema version, now 1. A file with a higher version is refused. To change the schema, raise `SCHEMA_VERSION` in `Database`, update `schema.sql`, and add a step that upgrades existing files. There is no upgrade step yet, because this is the first version.
