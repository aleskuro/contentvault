# Architecture

Content Vault is a Java Swing program built as model, view and controller. This page explains the parts and the rules that hold them together, for developers who are new to the code.

## Packages

Everything is under `src/com/contentvault`.

| Package | Contains | May use |
| --- | --- | --- |
| `model` | Ideas, labels, resources and the other records. `VaultModel` holds the open workspace | `structure`, `algorithm` |
| `data` | SQLite access, one DAO per area, and storage of uploaded files | `model` |
| `controller` | Rules, permissions, saving, history and undo | `model`, `data`, `algorithm`, `structure`, `util` |
| `view` | Windows, screens, dialogs and components | `controller`, `model`, `algorithm`, `structure`, `util` |
| `algorithm` | Merge sort, binary search, linear search, title similarity | nothing |
| `structure` | `UndoStack` and `RecentQueue` | nothing |
| `util` | Validation, reading typed dates and numbers, CSV, JSON, password hashing | nothing |

Views never touch the database. The only class they use from `data` is `DataAccessException`, to report a failed save. `AppContext` creates the controllers and hands them to the views.

## What happens when something changes

1. A view calls a controller, for example `app.ideas().update(idea, i -> i.setTitle("New"))`.
2. The controller checks the role, applies the edit and validates the result.
3. It saves the change and a history line in one transaction. If anything fails, the objects in memory are put back, so the screen never shows something that is not saved.
4. It pushes an undo step and calls `VaultModel.fireChanged()`.
5. `MainFrame` refreshes the open screen and the sidebar once, however many changes came in.

`MainFrame.run` wraps controller calls and shows validation, permission and storage problems. `runWithUndo` also offers an Undo button that only takes back that one change.

## Screens

Every page extends `Screen`. A screen implements `update()`, which reads the model and fills the page. `leave()` saves text that is still being typed. `MainFrame` keeps the sidebar pages, so their filters survive, and keeps opened pages on a stack for Back.

`Autosave` saves text fields shortly after typing stops and never changes a field while someone is typing in it.

To add a page: add it to `Page`, write a `Screen`, and create it in `MainFrame.createPage`.

## Data structures and algorithms

| What | Where | Why |
| --- | --- | --- |
| Stack | `UndoStack`, and Back in `MainFrame` | The last step is the first one taken back |
| Queue on a `LinkedList` | `RecentQueue` for recently added and recently viewed ideas | The oldest entry leaves when a new one arrives |
| `LinkedList` | Activity history in `VaultModel` | Entries are added at the front and dropped at the back |
| `ArrayList` | All records in `VaultModel` | Fast access by position, which binary search needs |
| Merge sort | `MergeSort` | Stable, and equally fast for any starting order |
| Binary search | `BinarySearch` for IDs, beginnings of titles, and dates | Few steps in a sorted list |
| Linear search | `LinearSearch` for filters and parts of words | These have no order to make use of |

## Accounts and access

Passwords are stored as salted PBKDF2 hashes. Every record belongs to a workspace, and only the open workspace is loaded. Owners manage members, editors change content, viewers read. The controllers enforce this. The views only hide what would be refused.

`FolderLock` keeps a second copy of the program out of a data folder, because two copies in memory would overwrite each other.

## Tests

`VaultTestBase` opens a real database in a temporary folder. `ViewTestBase` adds the main window without showing it and sends it mouse and keyboard events. Dialogs are answered through `FormDialog.setPresenter`, so no test waits for a person. `FailedSaveTest` makes saving fail and checks that memory is put back; add new operations to it.
