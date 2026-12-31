package com.contentvault.view;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.IOException;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Stack;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

import javax.swing.JFrame;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;

import com.formdev.flatlaf.extras.FlatSVGUtils;

import com.contentvault.controller.AppContext;
import com.contentvault.data.DataAccessException;
import com.contentvault.model.Campaign;
import com.contentvault.model.ContentCollection;
import com.contentvault.model.Idea;
import com.contentvault.model.IdeaFilter;
import com.contentvault.model.IdeaStatus;
import com.contentvault.model.ResearchRecord;
import com.contentvault.model.Resource;
import com.contentvault.model.Workspace;
import com.contentvault.structure.Change;
import com.contentvault.util.AccessDeniedException;
import com.contentvault.util.ValidationException;
import com.contentvault.view.component.Dialogs;
import com.contentvault.view.component.Popover;
import com.contentvault.view.component.Toast;
import com.contentvault.view.dialog.CaptureDialog;
import com.contentvault.view.dialog.IdeaDialog;
import com.contentvault.view.dialog.ShortcutsDialog;
import com.contentvault.view.screen.ArchiveScreen;
import com.contentvault.view.screen.CalendarScreen;
import com.contentvault.view.screen.CampaignScreen;
import com.contentvault.view.screen.CaptureScreen;
import com.contentvault.view.screen.CollectionScreen;
import com.contentvault.view.screen.CollectionsScreen;
import com.contentvault.view.screen.DashboardScreen;
import com.contentvault.view.screen.HomeScreen;
import com.contentvault.view.screen.IdeaScreen;
import com.contentvault.view.screen.IdeasScreen;
import com.contentvault.view.screen.InboxScreen;
import com.contentvault.view.screen.LibraryScreen;
import com.contentvault.view.screen.ResearchScreen;
import com.contentvault.view.screen.SearchScreen;
import com.contentvault.view.screen.SettingsScreen;
import com.contentvault.view.screen.TrashScreen;
import com.contentvault.view.theme.Icons;
import com.contentvault.view.theme.Theme;

/** The main window. Shows one screen at a time and handles everything screens have in common. */
public class MainFrame extends JFrame {

    private static final long serialVersionUID = 1L;

    /** Work that may fail because of a file. */
    @FunctionalInterface
    public interface FileAction {
        void run() throws IOException;
    }

    private final transient AppContext app;
    private final Sidebar sidebar;
    private final JPanel stage = new JPanel(new BorderLayout());
    /** Sidebar pages are kept, so their filters are still there on return. */
    private final Map<Page, Screen> pages = new EnumMap<>(Page.class);
    /** Screens to go back to. The last one visited is on top. */
    private final Stack<Screen> history = new Stack<>();
    private final transient Runnable modelListener = this::scheduleRefresh;
    private Screen current;
    private boolean refreshPending;

    public MainFrame(AppContext app) {
        super("Content Vault");
        this.app = app;
        setIconImages(FlatSVGUtils.createWindowIconImages("/com/contentvault/view/icons/logo.svg"));
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent event) { exit(); }
        });
        setMinimumSize(new Dimension(960, 600));
        setSize(1320, 840);
        setLocationRelativeTo(null);

        sidebar = new Sidebar(this);
        stage.setBackground(Theme.color("content"));
        JPanel root = new JPanel(new BorderLayout());
        root.add(sidebar, BorderLayout.WEST);
        root.add(stage, BorderLayout.CENTER);
        setContentPane(root);
        setJMenuBar(createMenuBar());
        app.getModel().addListener(modelListener);
        show(Page.HOME);
    }

    public AppContext getApp() { return app; }

    /** Whether the person who is signed in may change things in the open workspace. */
    public boolean canEdit() { return app.getModel().getWorkspace().getRole().canEdit(); }

    /** Like {@link #canEdit()}, and explains it if the answer is no. */
    public boolean checkCanEdit() {
        if (!canEdit()) {
            toast("You can view this workspace but not change it");
        }
        return canEdit();
    }

    // Navigation

    /** Opens a page from the sidebar. */
    public void show(Page page) {
        history.clear();
        display(pages.computeIfAbsent(page, this::createPage));
    }

    private Screen createPage(Page page) {
        return switch (page) {
            case HOME -> new HomeScreen(this);
            case DASHBOARD -> new DashboardScreen(this);
            case CAPTURE -> new CaptureScreen(this);
            case INBOX -> new InboxScreen(this);
            case IDEAS -> new IdeasScreen(this);
            case COLLECTIONS -> new CollectionsScreen(this);
            case LIBRARY -> new LibraryScreen(this);
            case RESEARCH -> new ResearchScreen(this);
            case CALENDAR -> new CalendarScreen(this);
            case ARCHIVE -> new ArchiveScreen(this);
            case TRASH -> new TrashScreen(this);
            case SETTINGS -> new SettingsScreen(this);
        };
    }

    /** Opens a screen on top of the current one. Back returns to it. */
    public void open(Screen screen) {
        if (current != null && current != screen) {
            history.push(current);
        }
        display(screen);
    }

    public void back() {
        if (!history.isEmpty()) {
            display(history.pop());
        }
    }

    private void display(Screen screen) {
        Popover.closeAll(getRootPane());
        if (current != null && current != screen) {
            current.leave();
            stage.remove(current);
        }
        current = screen;
        stage.add(screen, BorderLayout.CENTER);
        screen.setBackVisible(!history.isEmpty());
        refresh();
        stage.revalidate();
        stage.repaint();
    }

    public Screen getCurrent() { return current; }

    /** Whether the page of this idea is open. */
    public boolean shows(Idea idea) { return current instanceof IdeaScreen screen && screen.getIdea() == idea; }

    /** The sidebar page to highlight: the open one, or else the one the open screen was reached from. */
    private Page currentPage() {
        Page start = pageOf(history.isEmpty() ? current : history.firstElement());
        Page open = pageOf(current);
        return open == null ? start : open;
    }

    private Page pageOf(Screen screen) {
        for (Map.Entry<Page, Screen> entry : pages.entrySet()) {
            if (entry.getValue() == screen) {
                return entry.getKey();
            }
        }
        return null;
    }

    public void openIdea(Idea idea) {
        app.ideas().recordView(idea);
        open(new IdeaScreen(this, idea));
    }

    /** Opens All Ideas with these filters. */
    public void openIdeas(IdeaFilter filter) {
        IdeasScreen ideas = (IdeasScreen) pages.computeIfAbsent(Page.IDEAS, this::createPage);
        ideas.setFilter(filter);
        show(Page.IDEAS);
    }

    public void openIdeas(Consumer<IdeaFilter> setup) {
        IdeaFilter filter = new IdeaFilter();
        setup.accept(filter);
        openIdeas(filter);
    }

    public void openResource(Resource resource) {
        LibraryScreen library = (LibraryScreen) pages.computeIfAbsent(Page.LIBRARY, this::createPage);
        open(library);
        library.select(resource);
    }

    public void openResearch(ResearchRecord record) {
        ResearchScreen research = (ResearchScreen) pages.computeIfAbsent(Page.RESEARCH, this::createPage);
        open(research);
        research.select(record);
    }

    public void openCollection(ContentCollection collection) {
        open(new CollectionScreen(this, collection));
    }

    public void openCampaign(Campaign campaign) {
        open(new CampaignScreen(this, campaign));
    }

    public void openSearch(String text) {
        if (current instanceof SearchScreen search) {
            search.focusSearch();
            return;
        }
        SearchScreen search = new SearchScreen(this, text);
        open(search);
        search.focusSearch();
    }

    // Data changes

    /** Several changes in a row lead to a single refresh. */
    private void scheduleRefresh() {
        if (!refreshPending) {
            refreshPending = true;
            SwingUtilities.invokeLater(() -> {
                refreshPending = false;
                refresh();
            });
        }
    }

    private void refresh() {
        if (app.getModel() == null) {
            return; // Signed out in the meantime.
        }
        if (!current.isValidTarget()) {
            history.removeIf(screen -> !screen.isValidTarget());
            if (history.isEmpty()) {
                show(Page.IDEAS);
            } else {
                back();
            }
            return;
        }
        current.refresh();
        sidebar.refresh(current instanceof SearchScreen ? null : currentPage());
        setTitle(current.getTitle() + " – Content Vault");
    }

    /** Runs an action and explains the problem if it fails. Returns whether it worked. */
    public boolean run(Runnable action) {
        try {
            action.run();
            return true;
        } catch (ValidationException | AccessDeniedException problem) {
            toast(problem.getMessage());
        } catch (DataAccessException problem) {
            Dialogs.message(this, "Not saved", problem.getMessage() + ". Your last change was not saved. Try again, and restart the program if it keeps failing.");
        }
        return false;
    }

    public boolean runWithFiles(FileAction action) {
        return run(() -> {
            try {
                action.run();
            } catch (IOException problem) {
                Dialogs.message(this, "File problem", explain(problem));
            }
        });
    }

    /** Does slow file work without freezing the window, then hands over the result. */
    public <T> void inBackground(String message, Callable<T> work, Consumer<T> whenDone) {
        toast(message);
        new SwingWorker<T, Void>() {
            @Override
            protected T doInBackground() throws Exception { return work.call(); }

            @Override
            protected void done() {
                try {
                    T result = get();
                    MainFrame.this.run(() -> whenDone.accept(result));
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException problem) {
                    Dialogs.message(MainFrame.this, "File problem", explain(problem.getCause()));
                }
            }
        }.execute();
    }

    private static String explain(Throwable problem) {
        String message = problem.getMessage() == null ? problem.getClass().getSimpleName() : problem.getMessage();
        return problem instanceof java.nio.file.FileSystemException && !message.contains(" ")
                ? "The file could not be used: " + message : message;
    }

    // Messages and undo

    public void toast(String message) {
        Toast.show(getRootPane(), message, null, null);
    }

    /** Runs a change, confirms it, and offers to take it back if that is possible. Returns whether it worked. */
    public boolean runWithUndo(String message, Runnable action) {
        Change before = latestChange();
        boolean worked = run(action);
        if (worked) {
            toastWithUndo(message, before);
        }
        return worked;
    }

    /** What Ctrl+Z would take back now, or null. */
    public Change latestChange() { return app.getModel().getUndoStack().peek(); }

    /**
     * Confirms a change.
     *
     * @param before the latest change from before it. If that is still the latest one, there is nothing to undo
     */
    public void toastWithUndo(String message, Change before) {
        Change made = latestChange();
        Toast.show(getRootPane(), message, made == null || made == before ? null : "Undo", () -> undoOnly(made));
    }

    /** The button in a message takes back the change it talks about, and never another one. */
    private void undoOnly(Change change) {
        current.leave();
        if (latestChange() == change) {
            undo();
        } else {
            toast("Something else changed after that. Press Ctrl+Z to go back step by step.");
        }
    }

    public void toastWithAction(String message, String actionText, Runnable action) {
        Toast.show(getRootPane(), message, actionText, action);
    }

    public void undo() {
        current.leave(); // Text that is still being typed becomes part of the history first.
        run(() -> {
            Change change = app.getModel().getUndoStack().undo();
            toast(change == null ? "Nothing to undo" : "Undone: " + change.getDescription());
        });
    }

    public void redo() {
        run(() -> {
            Change change = app.getModel().getUndoStack().redo();
            toast(change == null ? "Nothing to redo" : "Done again: " + change.getDescription());
        });
    }

    // Actions available everywhere

    public void newIdea() {
        newIdea(new Idea());
    }

    /** Opens the new idea window with some values already filled in. */
    public void newIdea(Idea draft) {
        if (checkCanEdit()) {
            new IdeaDialog(this, draft).open();
        }
    }

    public void quickCapture() {
        if (checkCanEdit()) {
            new CaptureDialog(this).open();
        }
    }

    public void moveToTrash(List<Idea> ideas) {
        current.leave(); // Saves what is being typed. In the trash an idea can no longer change.
        runWithUndo(ideas.size() == 1 ? "Moved to the trash" : ideas.size() + " ideas moved to the trash",
                () -> app.trash().moveToTrash(ideas));
    }

    public void changeStatus(Idea idea, IdeaStatus status) {
        if (idea.getStatus() != status) {
            runWithUndo(idea.getKey() + " moved to " + status.getLabel(), () -> app.ideas().move(idea, status, null));
        }
    }

    public void switchWorkspace(Workspace workspace) {
        current.leave();
        if (run(() -> app.workspaces().open(workspace))) {
            rebuild(Page.HOME);
        }
    }

    /** Opens a fresh window, for a new workspace or a new colour theme. */
    public void rebuild(Page page) {
        MainFrame next = new MainFrame(app);
        next.setBounds(getBounds());
        next.setExtendedState(getExtendedState());
        next.show(page);
        next.setVisible(true);
        dispose();
    }

    public void signOut() {
        current.leave();
        app.auth().signOut();
        new LoginFrame(app).setVisible(true);
        dispose();
    }

    private void exit() {
        current.leave();
        dispose();
        app.close();
        System.exit(0);
    }

    // Menu bar

    private JMenuBar createMenuBar() {
        JMenu file = new JMenu("File");
        file.add(item("New idea…", "ctrl N", this::newIdea));
        file.add(item("Quick capture…", "ctrl shift N", this::quickCapture));
        file.addSeparator();
        file.add(item("Sign out", null, this::signOut));
        file.add(item("Exit", null, this::exit));

        JMenu edit = new JMenu("Edit");
        edit.add(item("Undo", "ctrl Z", this::undo));
        edit.add(item("Redo", "ctrl Y", this::redo));
        edit.addSeparator();
        edit.add(item("Search everything", "ctrl K", () -> openSearch("")));
        edit.add(item("Search this page", "ctrl F", () -> current.focusSearch()));

        JMenu go = new JMenu("Go");
        go.add(item("Back", "alt LEFT", this::back));
        go.addSeparator();
        for (Page page : Page.values()) {
            JMenuItem item = item(page.getTitle(), page.ordinal() < 9 ? "alt " + (page.ordinal() + 1) : null, () -> show(page));
            item.setIcon(Icons.get(page.getIcon(), 14));
            go.add(item);
        }

        JMenu help = new JMenu("Help");
        help.add(item("Keyboard shortcuts", "F1", () -> new ShortcutsDialog(this).open()));
        help.add(item("About Content Vault", null, () -> Dialogs.message(this, "About Content Vault",
                "Content Vault keeps content ideas, research and assets in one place.\n\nYour data is stored on this computer in "
                        + app.getFolder())));

        JMenuBar bar = new JMenuBar();
        for (JMenu menu : List.of(file, edit, go, help)) {
            bar.add(menu);
        }
        return bar;
    }

    private static JMenuItem item(String text, String key, Runnable action) {
        JMenuItem item = new JMenuItem(text);
        if (key != null) {
            item.setAccelerator(KeyStroke.getKeyStroke(key));
        }
        item.addActionListener(event -> action.run());
        return item;
    }

    @Override
    public void dispose() {
        if (app.getModel() != null) {
            app.getModel().removeListener(modelListener);
        }
        super.dispose();
    }
}
