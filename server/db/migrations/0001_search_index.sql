-- Full-text index over search_documents. The trigram tokenizer matches any
-- part of a word that is three characters or longer.
CREATE VIRTUAL TABLE `search_fts` USING fts5(
	title, description, hooks, script, caption, notes, keywords, body,
	content='search_documents',
	content_rowid='id',
	tokenize='trigram remove_diacritics 1'
);
--> statement-breakpoint
CREATE TRIGGER `search_documents_after_insert` AFTER INSERT ON `search_documents` BEGIN
	INSERT INTO search_fts(rowid, title, description, hooks, script, caption, notes, keywords, body)
	VALUES (new.id, new.title, new.description, new.hooks, new.script, new.caption, new.notes, new.keywords, new.body);
END;
--> statement-breakpoint
CREATE TRIGGER `search_documents_after_delete` AFTER DELETE ON `search_documents` BEGIN
	INSERT INTO search_fts(search_fts, rowid, title, description, hooks, script, caption, notes, keywords, body)
	VALUES ('delete', old.id, old.title, old.description, old.hooks, old.script, old.caption, old.notes, old.keywords, old.body);
END;
--> statement-breakpoint
CREATE TRIGGER `search_documents_after_update` AFTER UPDATE ON `search_documents` BEGIN
	INSERT INTO search_fts(search_fts, rowid, title, description, hooks, script, caption, notes, keywords, body)
	VALUES ('delete', old.id, old.title, old.description, old.hooks, old.script, old.caption, old.notes, old.keywords, old.body);
	INSERT INTO search_fts(rowid, title, description, hooks, script, caption, notes, keywords, body)
	VALUES (new.id, new.title, new.description, new.hooks, new.script, new.caption, new.notes, new.keywords, new.body);
END;
