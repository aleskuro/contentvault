package com.contentvault.controller;

import java.nio.file.Path;

import com.contentvault.data.Database;
import com.contentvault.data.FileStore;
import com.contentvault.data.IdeaDao;
import com.contentvault.data.LabelDao;
import com.contentvault.data.LibraryDao;
import com.contentvault.data.PlanningDao;
import com.contentvault.data.UserDao;
import com.contentvault.data.VaultLoader;
import com.contentvault.model.User;
import com.contentvault.model.VaultModel;
import com.contentvault.model.Workspace;

/**
 * Connects the parts of the application. Holds the open database, the signed-in
 * user, the open workspace and one of each controller.
 */
public class AppContext implements AutoCloseable {

    private final Path folder;
    private final Database database;
    private final FileStore files;
    private final UserDao userDao;
    private final LabelDao labelDao;
    private final IdeaDao ideaDao;
    private final LibraryDao libraryDao;
    private final PlanningDao planningDao;

    private final AuthController auth = new AuthController(this);
    private final WorkspaceController workspaces = new WorkspaceController(this);
    private final IdeaController ideas = new IdeaController(this);
    private final OrganizationController organization = new OrganizationController(this);
    private final LibraryController library = new LibraryController(this);
    private final ResearchController research = new ResearchController(this);
    private final TrashController trash = new TrashController(this);
    private final CalendarController calendar = new CalendarController(this);
    private final SearchController search = new SearchController(this);
    private final DashboardController dashboard = new DashboardController(this);
    private final ExportController export = new ExportController(this);

    private User user;
    private VaultModel model;

    /** Opens the data folder, creating it on first use. */
    public AppContext(Path folder) {
        this.folder = folder;
        database = new Database(folder.resolve("vault.db"));
        files = new FileStore(folder.resolve("files"));
        userDao = new UserDao(database);
        labelDao = new LabelDao(database);
        ideaDao = new IdeaDao(database);
        libraryDao = new LibraryDao(database);
        planningDao = new PlanningDao(database);
    }

    /** Loads a workspace and makes it the open one. */
    void openWorkspace(Workspace workspace) {
        model = new VaultLoader(database).load(workspace, user.getId());
        userDao.saveSetting("workspace." + user.getId(), String.valueOf(workspace.getId()));
    }

    void setUser(User user) {
        this.user = user;
        if (user == null) {
            model = null;
        }
    }

    public Path getFolder() { return folder; }
    public User getUser() { return user; }
    public VaultModel getModel() { return model; }

    Database getDatabase() { return database; }
    FileStore getFiles() { return files; }
    UserDao getUserDao() { return userDao; }
    LabelDao getLabelDao() { return labelDao; }
    IdeaDao getIdeaDao() { return ideaDao; }
    LibraryDao getLibraryDao() { return libraryDao; }
    PlanningDao getPlanningDao() { return planningDao; }

    public AuthController auth() { return auth; }
    public WorkspaceController workspaces() { return workspaces; }
    public IdeaController ideas() { return ideas; }
    public OrganizationController organization() { return organization; }
    public LibraryController library() { return library; }
    public ResearchController research() { return research; }
    public TrashController trash() { return trash; }
    public CalendarController calendar() { return calendar; }
    public SearchController search() { return search; }
    public DashboardController dashboard() { return dashboard; }
    public ExportController export() { return export; }

    /** A preference saved on this computer, or the fallback when it was never set. */
    public String getSetting(String name, String fallback) {
        String value = userDao.getSetting(name);
        return value == null ? fallback : value;
    }

    public void saveSetting(String name, String value) {
        userDao.saveSetting(name, value);
    }

    @Override
    public void close() {
        database.close();
    }
}
