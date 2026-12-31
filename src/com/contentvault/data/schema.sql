-- Content Vault database, version 1.
-- Dates are ISO 8601 text, which sorts correctly. Lists are stored one entry per line.

CREATE TABLE users (
    id            INTEGER PRIMARY KEY AUTOINCREMENT,
    name          TEXT NOT NULL,
    email         TEXT NOT NULL UNIQUE COLLATE NOCASE,
    password_hash TEXT NOT NULL,
    created_at    TEXT NOT NULL,
    updated_at    TEXT NOT NULL
);

CREATE TABLE workspaces (
    id           INTEGER PRIMARY KEY AUTOINCREMENT,
    name         TEXT NOT NULL,
    idea_counter INTEGER NOT NULL DEFAULT 0,
    created_at   TEXT NOT NULL,
    updated_at   TEXT NOT NULL
);

CREATE TABLE workspace_members (
    workspace_id INTEGER NOT NULL REFERENCES workspaces(id) ON DELETE CASCADE,
    user_id      INTEGER NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    role         TEXT NOT NULL CHECK (role IN ('OWNER', 'EDITOR', 'VIEWER')),
    joined_at    TEXT NOT NULL,
    PRIMARY KEY (workspace_id, user_id)
);
CREATE INDEX workspace_members_user ON workspace_members(user_id);

CREATE TABLE categories (
    id           INTEGER PRIMARY KEY AUTOINCREMENT,
    workspace_id INTEGER NOT NULL REFERENCES workspaces(id) ON DELETE CASCADE,
    name         TEXT NOT NULL COLLATE NOCASE,
    description  TEXT NOT NULL DEFAULT '',
    color        TEXT NOT NULL,
    icon         TEXT NOT NULL DEFAULT 'folder',
    position     INTEGER NOT NULL DEFAULT 0,
    created_at   TEXT NOT NULL,
    updated_at   TEXT NOT NULL,
    UNIQUE (workspace_id, name)
);

CREATE TABLE tags (
    id           INTEGER PRIMARY KEY AUTOINCREMENT,
    workspace_id INTEGER NOT NULL REFERENCES workspaces(id) ON DELETE CASCADE,
    name         TEXT NOT NULL COLLATE NOCASE,
    description  TEXT NOT NULL DEFAULT '',
    color        TEXT NOT NULL,
    created_at   TEXT NOT NULL,
    updated_at   TEXT NOT NULL,
    UNIQUE (workspace_id, name)
);

CREATE TABLE content_pillars (
    id           INTEGER PRIMARY KEY AUTOINCREMENT,
    workspace_id INTEGER NOT NULL REFERENCES workspaces(id) ON DELETE CASCADE,
    name         TEXT NOT NULL COLLATE NOCASE,
    description  TEXT NOT NULL DEFAULT '',
    color        TEXT NOT NULL,
    created_at   TEXT NOT NULL,
    updated_at   TEXT NOT NULL,
    UNIQUE (workspace_id, name)
);

-- A row with a parent is a subtopic.
CREATE TABLE topics (
    id           INTEGER PRIMARY KEY AUTOINCREMENT,
    workspace_id INTEGER NOT NULL REFERENCES workspaces(id) ON DELETE CASCADE,
    parent_id    INTEGER REFERENCES topics(id) ON DELETE CASCADE,
    name         TEXT NOT NULL COLLATE NOCASE,
    description  TEXT NOT NULL DEFAULT '',
    color        TEXT NOT NULL,
    created_at   TEXT NOT NULL,
    updated_at   TEXT NOT NULL
);
CREATE UNIQUE INDEX topics_name ON topics(workspace_id, name) WHERE parent_id IS NULL;
CREATE UNIQUE INDEX subtopics_name ON topics(parent_id, name) WHERE parent_id IS NOT NULL;

CREATE TABLE collections (
    id           INTEGER PRIMARY KEY AUTOINCREMENT,
    workspace_id INTEGER NOT NULL REFERENCES workspaces(id) ON DELETE CASCADE,
    name         TEXT NOT NULL COLLATE NOCASE,
    description  TEXT NOT NULL DEFAULT '',
    color        TEXT NOT NULL,
    icon         TEXT NOT NULL DEFAULT 'folder',
    created_at   TEXT NOT NULL,
    updated_at   TEXT NOT NULL,
    UNIQUE (workspace_id, name)
);

CREATE TABLE campaigns (
    id           INTEGER PRIMARY KEY AUTOINCREMENT,
    workspace_id INTEGER NOT NULL REFERENCES workspaces(id) ON DELETE CASCADE,
    name         TEXT NOT NULL COLLATE NOCASE,
    description  TEXT NOT NULL DEFAULT '',
    color        TEXT NOT NULL,
    goal         TEXT NOT NULL DEFAULT '',
    status       TEXT NOT NULL CHECK (status IN ('PLANNED', 'ACTIVE', 'COMPLETED')),
    start_date   TEXT,
    end_date     TEXT,
    created_at   TEXT NOT NULL,
    updated_at   TEXT NOT NULL,
    UNIQUE (workspace_id, name),
    CHECK (start_date IS NULL OR end_date IS NULL OR start_date <= end_date)
);

CREATE TABLE ideas (
    id                INTEGER PRIMARY KEY AUTOINCREMENT,
    workspace_id      INTEGER NOT NULL REFERENCES workspaces(id) ON DELETE CASCADE,
    number            INTEGER NOT NULL,
    title             TEXT NOT NULL CHECK (length(trim(title)) > 0),
    description       TEXT NOT NULL DEFAULT '',
    status            TEXT NOT NULL CHECK (status IN ('INBOX', 'BACKLOG', 'RESEARCHING', 'DEVELOPING',
                                                      'READY', 'IN_PRODUCTION', 'PUBLISHED', 'ARCHIVED')),
    previous_status   TEXT,
    priority          TEXT NOT NULL CHECK (priority IN ('NONE', 'LOW', 'MEDIUM', 'HIGH', 'URGENT')),
    position          REAL NOT NULL DEFAULT 0,
    category_id       INTEGER REFERENCES categories(id) ON DELETE SET NULL,
    platform          TEXT,
    format            TEXT,
    objective         TEXT,
    target_audience   TEXT NOT NULL DEFAULT '',
    core_message      TEXT NOT NULL DEFAULT '',
    audience_problem  TEXT NOT NULL DEFAULT '',
    angle             TEXT NOT NULL DEFAULT '',
    hook              TEXT NOT NULL DEFAULT '',
    alternative_hooks TEXT NOT NULL DEFAULT '',
    talking_points    TEXT NOT NULL DEFAULT '',
    outline           TEXT NOT NULL DEFAULT '',
    script            TEXT NOT NULL DEFAULT '',
    caption           TEXT NOT NULL DEFAULT '',
    call_to_action    TEXT NOT NULL DEFAULT '',
    notes             TEXT NOT NULL DEFAULT '',
    effort_hours      INTEGER CHECK (effort_hours IS NULL OR effort_hours >= 0),
    due_date          TEXT,
    publish_date      TEXT,
    publish_time      TEXT,
    published_at      TEXT,
    created_by        INTEGER REFERENCES users(id) ON DELETE SET NULL,
    created_at        TEXT NOT NULL,
    updated_at        TEXT NOT NULL,
    deleted_at        TEXT,
    UNIQUE (workspace_id, number)
);
CREATE INDEX ideas_status ON ideas(workspace_id, deleted_at, status, position);
CREATE INDEX ideas_category ON ideas(category_id);
CREATE INDEX ideas_publish_date ON ideas(workspace_id, publish_date);

CREATE TABLE resources (
    id           INTEGER PRIMARY KEY AUTOINCREMENT,
    workspace_id INTEGER NOT NULL REFERENCES workspaces(id) ON DELETE CASCADE,
    type         TEXT NOT NULL,
    title        TEXT NOT NULL CHECK (length(trim(title)) > 0),
    description  TEXT NOT NULL DEFAULT '',
    body         TEXT NOT NULL DEFAULT '',
    url          TEXT NOT NULL DEFAULT '',
    created_by   INTEGER REFERENCES users(id) ON DELETE SET NULL,
    created_at   TEXT NOT NULL,
    updated_at   TEXT NOT NULL,
    archived_at  TEXT,
    deleted_at   TEXT
);
CREATE INDEX resources_workspace ON resources(workspace_id, deleted_at, type);

CREATE TABLE research_records (
    id           INTEGER PRIMARY KEY AUTOINCREMENT,
    workspace_id INTEGER NOT NULL REFERENCES workspaces(id) ON DELETE CASCADE,
    type         TEXT NOT NULL,
    title        TEXT NOT NULL CHECK (length(trim(title)) > 0),
    description  TEXT NOT NULL DEFAULT '',
    url          TEXT NOT NULL DEFAULT '',
    source       TEXT NOT NULL DEFAULT '',
    published_on TEXT,
    notes        TEXT NOT NULL DEFAULT '',
    key_findings TEXT NOT NULL DEFAULT '',
    created_by   INTEGER REFERENCES users(id) ON DELETE SET NULL,
    created_at   TEXT NOT NULL,
    updated_at   TEXT NOT NULL,
    archived_at  TEXT,
    deleted_at   TEXT
);
CREATE INDEX research_workspace ON research_records(workspace_id, deleted_at, type);

-- Details of files kept in the data folder. A resource has one file, a research record can have many.
CREATE TABLE attachments (
    id           INTEGER PRIMARY KEY AUTOINCREMENT,
    workspace_id INTEGER NOT NULL REFERENCES workspaces(id) ON DELETE CASCADE,
    resource_id  INTEGER UNIQUE REFERENCES resources(id) ON DELETE CASCADE,
    research_id  INTEGER REFERENCES research_records(id) ON DELETE CASCADE,
    file_name    TEXT NOT NULL,
    stored_name  TEXT NOT NULL UNIQUE,
    size_bytes   INTEGER NOT NULL,
    created_at   TEXT NOT NULL,
    updated_at   TEXT NOT NULL,
    CHECK ((resource_id IS NULL) <> (research_id IS NULL))
);
CREATE INDEX attachments_research ON attachments(research_id);

-- Many-to-many links.
CREATE TABLE idea_tags (
    idea_id INTEGER NOT NULL REFERENCES ideas(id) ON DELETE CASCADE,
    tag_id  INTEGER NOT NULL REFERENCES tags(id) ON DELETE CASCADE,
    PRIMARY KEY (idea_id, tag_id)
);
CREATE INDEX idea_tags_tag ON idea_tags(tag_id);

CREATE TABLE idea_pillars (
    idea_id   INTEGER NOT NULL REFERENCES ideas(id) ON DELETE CASCADE,
    pillar_id INTEGER NOT NULL REFERENCES content_pillars(id) ON DELETE CASCADE,
    PRIMARY KEY (idea_id, pillar_id)
);
CREATE INDEX idea_pillars_pillar ON idea_pillars(pillar_id);

CREATE TABLE idea_topics (
    idea_id  INTEGER NOT NULL REFERENCES ideas(id) ON DELETE CASCADE,
    topic_id INTEGER NOT NULL REFERENCES topics(id) ON DELETE CASCADE,
    PRIMARY KEY (idea_id, topic_id)
);
CREATE INDEX idea_topics_topic ON idea_topics(topic_id);

CREATE TABLE idea_campaigns (
    idea_id     INTEGER NOT NULL REFERENCES ideas(id) ON DELETE CASCADE,
    campaign_id INTEGER NOT NULL REFERENCES campaigns(id) ON DELETE CASCADE,
    PRIMARY KEY (idea_id, campaign_id)
);
CREATE INDEX idea_campaigns_campaign ON idea_campaigns(campaign_id);

CREATE TABLE idea_resources (
    idea_id     INTEGER NOT NULL REFERENCES ideas(id) ON DELETE CASCADE,
    resource_id INTEGER NOT NULL REFERENCES resources(id) ON DELETE CASCADE,
    PRIMARY KEY (idea_id, resource_id)
);
CREATE INDEX idea_resources_resource ON idea_resources(resource_id);

CREATE TABLE idea_research (
    idea_id     INTEGER NOT NULL REFERENCES ideas(id) ON DELETE CASCADE,
    research_id INTEGER NOT NULL REFERENCES research_records(id) ON DELETE CASCADE,
    PRIMARY KEY (idea_id, research_id)
);
CREATE INDEX idea_research_research ON idea_research(research_id);

-- Related ideas. The smaller ID always comes first, so a pair is stored once.
CREATE TABLE idea_links (
    first_id  INTEGER NOT NULL REFERENCES ideas(id) ON DELETE CASCADE,
    second_id INTEGER NOT NULL REFERENCES ideas(id) ON DELETE CASCADE,
    PRIMARY KEY (first_id, second_id),
    CHECK (first_id < second_id)
);
CREATE INDEX idea_links_second ON idea_links(second_id);

CREATE TABLE collection_ideas (
    collection_id INTEGER NOT NULL REFERENCES collections(id) ON DELETE CASCADE,
    idea_id       INTEGER NOT NULL REFERENCES ideas(id) ON DELETE CASCADE,
    position      INTEGER NOT NULL,
    PRIMARY KEY (collection_id, idea_id)
);
CREATE INDEX collection_ideas_idea ON collection_ideas(idea_id);

CREATE TABLE collection_resources (
    collection_id INTEGER NOT NULL REFERENCES collections(id) ON DELETE CASCADE,
    resource_id   INTEGER NOT NULL REFERENCES resources(id) ON DELETE CASCADE,
    position      INTEGER NOT NULL,
    PRIMARY KEY (collection_id, resource_id)
);
CREATE INDEX collection_resources_resource ON collection_resources(resource_id);

CREATE TABLE resource_tags (
    resource_id INTEGER NOT NULL REFERENCES resources(id) ON DELETE CASCADE,
    tag_id      INTEGER NOT NULL REFERENCES tags(id) ON DELETE CASCADE,
    PRIMARY KEY (resource_id, tag_id)
);
CREATE INDEX resource_tags_tag ON resource_tags(tag_id);

CREATE TABLE research_tags (
    research_id INTEGER NOT NULL REFERENCES research_records(id) ON DELETE CASCADE,
    tag_id      INTEGER NOT NULL REFERENCES tags(id) ON DELETE CASCADE,
    PRIMARY KEY (research_id, tag_id)
);
CREATE INDEX research_tags_tag ON research_tags(tag_id);

CREATE TABLE content_drafts (
    id         INTEGER PRIMARY KEY AUTOINCREMENT,
    idea_id    INTEGER NOT NULL REFERENCES ideas(id) ON DELETE CASCADE,
    field      TEXT NOT NULL CHECK (field IN ('SCRIPT', 'OUTLINE', 'CAPTION', 'HOOK')),
    label      TEXT NOT NULL DEFAULT '',
    body       TEXT NOT NULL,
    created_at TEXT NOT NULL,
    updated_at TEXT NOT NULL
);
CREATE INDEX content_drafts_idea ON content_drafts(idea_id, field);

CREATE TABLE idea_templates (
    id                INTEGER PRIMARY KEY AUTOINCREMENT,
    workspace_id      INTEGER NOT NULL REFERENCES workspaces(id) ON DELETE CASCADE,
    name              TEXT NOT NULL COLLATE NOCASE,
    description       TEXT NOT NULL DEFAULT '',
    priority          TEXT NOT NULL DEFAULT 'NONE',
    category_id       INTEGER REFERENCES categories(id) ON DELETE SET NULL,
    platform          TEXT,
    format            TEXT,
    objective         TEXT,
    idea_description  TEXT NOT NULL DEFAULT '',
    target_audience   TEXT NOT NULL DEFAULT '',
    core_message      TEXT NOT NULL DEFAULT '',
    audience_problem  TEXT NOT NULL DEFAULT '',
    angle             TEXT NOT NULL DEFAULT '',
    hook              TEXT NOT NULL DEFAULT '',
    alternative_hooks TEXT NOT NULL DEFAULT '',
    talking_points    TEXT NOT NULL DEFAULT '',
    outline           TEXT NOT NULL DEFAULT '',
    script            TEXT NOT NULL DEFAULT '',
    caption           TEXT NOT NULL DEFAULT '',
    call_to_action    TEXT NOT NULL DEFAULT '',
    notes             TEXT NOT NULL DEFAULT '',
    effort_hours      INTEGER,
    created_at        TEXT NOT NULL,
    updated_at        TEXT NOT NULL,
    UNIQUE (workspace_id, name)
);

CREATE TABLE calendar_entries (
    id           INTEGER PRIMARY KEY AUTOINCREMENT,
    workspace_id INTEGER NOT NULL REFERENCES workspaces(id) ON DELETE CASCADE,
    idea_id      INTEGER REFERENCES ideas(id) ON DELETE CASCADE,
    title        TEXT NOT NULL,
    type         TEXT NOT NULL CHECK (type IN ('CROSSPOST', 'MILESTONE', 'TASK', 'EVENT')),
    date         TEXT NOT NULL,
    time         TEXT,
    platform     TEXT,
    notes        TEXT NOT NULL DEFAULT '',
    completed    INTEGER NOT NULL DEFAULT 0,
    created_at   TEXT NOT NULL,
    updated_at   TEXT NOT NULL
);
CREATE INDEX calendar_entries_date ON calendar_entries(workspace_id, date);
CREATE INDEX calendar_entries_idea ON calendar_entries(idea_id);

-- entity_id is not a foreign key, because history outlives the record it describes.
CREATE TABLE activity_logs (
    id           INTEGER PRIMARY KEY AUTOINCREMENT,
    workspace_id INTEGER NOT NULL REFERENCES workspaces(id) ON DELETE CASCADE,
    actor_id     INTEGER REFERENCES users(id) ON DELETE SET NULL,
    entity_type  TEXT NOT NULL,
    entity_id    INTEGER NOT NULL,
    entity_title TEXT NOT NULL,
    action       TEXT NOT NULL,
    details      TEXT NOT NULL DEFAULT '',
    created_at   TEXT NOT NULL,
    updated_at   TEXT NOT NULL
);
CREATE INDEX activity_logs_entity ON activity_logs(workspace_id, entity_type, entity_id);
CREATE INDEX activity_logs_date ON activity_logs(workspace_id, created_at);

CREATE TABLE saved_views (
    id           INTEGER PRIMARY KEY AUTOINCREMENT,
    workspace_id INTEGER NOT NULL REFERENCES workspaces(id) ON DELETE CASCADE,
    user_id      INTEGER NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    scope        TEXT NOT NULL CHECK (scope IN ('IDEAS', 'SEARCH')),
    name         TEXT NOT NULL COLLATE NOCASE,
    query        TEXT NOT NULL,
    created_at   TEXT NOT NULL,
    updated_at   TEXT NOT NULL,
    UNIQUE (workspace_id, user_id, scope, name)
);

CREATE TABLE recent_views (
    user_id   INTEGER NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    idea_id   INTEGER NOT NULL REFERENCES ideas(id) ON DELETE CASCADE,
    viewed_at TEXT NOT NULL,
    PRIMARY KEY (user_id, idea_id)
);

-- Preferences for this computer, such as the last email used to sign in.
CREATE TABLE settings (
    name  TEXT PRIMARY KEY,
    value TEXT NOT NULL
);
