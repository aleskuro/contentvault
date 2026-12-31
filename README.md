# Content Vault

Content Vault is a desktop program for collecting content ideas and turning them into finished work. Everything stays on your own computer. This page is for developers who want to run, change or test it.

## What it does

- **Ideas:** quick capture, an inbox for sorting, and one page per idea for strategy, script, research, assets and history. All Ideas shows them as a grid, list, table, board or calendar, with filters, sorting, pages and bulk changes.
- **Organization:** categories, tags, content pillars, topics with subtopics, collections and campaigns.
- **Content Library:** files, hooks, captions, scripts and links that can be used in several ideas.
- **Research Vault:** sources with key findings and attachments, linked to ideas in both directions.
- **Planning:** a calendar with month, week, day and list views. Drag an idea to a day to schedule it.
- **Overview:** a home page and a dashboard with live numbers, and a search across the whole vault.
- **Safety:** undo, an activity history, saved text versions, an archive, a trash, and CSV and JSON export.

## Run it

You need a JDK, version 17 or newer. All libraries are in `lib/`.

| With | Do this |
| --- | --- |
| Windows, nothing else installed | Double-click `run.bat` |
| NetBeans | Open the folder as a project and press Run |
| ANT | `ant run`, or `ant jar` to build `dist/ContentVault.jar` |
| VS Code | Install the Java extension pack and run `Main.java` |

To take the program to another computer, copy the whole `dist` folder. The jar needs the `lib` folder beside it.

Create an account on first start. It exists only on this computer. **A forgotten password cannot be recovered.**

## Where the data is

Data is in the `ContentVault` folder in your home folder: the database `vault.db`, plus the uploaded files. Copy the folder while the program is closed to make a backup. Only one copy of the program can use a folder at a time.

Passwords control who can sign in, but the data itself is not encrypted. Anyone who can read the folder can read its contents.

To use another folder, for example while testing:

```
run.bat -Dcontentvault.home=C:\temp\vault
```

## Test it

`ant test` runs all tests, and so does Test in NetBeans. The tests use temporary folders, never your own data. The window tests need a desktop session, but show no windows.

## Good to know

- PDF, video and audio files open in their own program. Images and plain text have a preview.
- Workspace members are accounts on the same computer. Nothing is synchronized over a network.
- Checking for duplicates takes a few seconds with thousands of similar titles.

## More

- [ARCHITECTURE.md](ARCHITECTURE.md): how the code is organized
- [DATABASE_SCHEMA.md](DATABASE_SCHEMA.md): the stored data
- [IMPLEMENTATION_PLAN.md](IMPLEMENTATION_PLAN.md): decisions and progress

The interface uses [FlatLaf](https://github.com/JFormDesigner/FlatLaf), the Inter font and [Lucide](https://lucide.dev) icons.
