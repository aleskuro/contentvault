package com.contentvault.data;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;

import com.contentvault.model.Member;
import com.contentvault.model.Role;
import com.contentvault.model.User;
import com.contentvault.model.Workspace;

/** Stores accounts, workspaces and who belongs to which workspace. */
public class UserDao {

    private final Database database;

    public UserDao(Database database) {
        this.database = database;
    }

    private static User readUser(ResultSet row) throws SQLException {
        User user = Rows.identity(new User(), row);
        user.setName(row.getString("name"));
        user.setEmail(row.getString("email"));
        user.setPasswordHash(row.getString("password_hash"));
        return user;
    }

    public User findByEmail(String email) {
        return database.queryOne("SELECT * FROM users WHERE email = ?", UserDao::readUser, email);
    }

    public void insert(User user) {
        user.setId(database.insert("users", new String[] {"name", "email", "password_hash", "created_at", "updated_at"},
                user.getName(), user.getEmail(), user.getPasswordHash(), user.getCreatedAt(), user.getUpdatedAt()));
    }

    public void update(User user) {
        database.updateById("users", new String[] {"name", "password_hash", "updated_at"}, user.getId(),
                user.getName(), user.getPasswordHash(), user.getUpdatedAt());
    }

    public List<Workspace> findWorkspaces(int userId) {
        return database.query("SELECT w.*, m.role FROM workspaces w JOIN workspace_members m ON m.workspace_id = w.id "
                + "WHERE m.user_id = ? ORDER BY m.joined_at, w.id", row -> {
                    Workspace workspace = Rows.identity(new Workspace(), row);
                    workspace.setName(row.getString("name"));
                    workspace.setRole(Rows.choice(row, "role", Role.class));
                    return workspace;
                }, userId);
    }

    /** Creates a workspace and makes the user its owner. */
    public void insertWorkspace(Workspace workspace, int ownerId) {
        workspace.setId(database.insert("workspaces", new String[] {"name", "created_at", "updated_at"},
                workspace.getName(), workspace.getCreatedAt(), workspace.getUpdatedAt()));
        addMember(workspace.getId(), ownerId, Role.OWNER);
        workspace.setRole(Role.OWNER);
    }

    public void renameWorkspace(Workspace workspace) {
        database.updateById("workspaces", new String[] {"name", "updated_at"}, workspace.getId(),
                workspace.getName(), workspace.getUpdatedAt());
    }

    public List<Member> findMembers(int workspaceId) {
        return database.query("SELECT u.id, u.name, u.email, m.role FROM workspace_members m JOIN users u ON u.id = m.user_id "
                + "WHERE m.workspace_id = ? ORDER BY m.joined_at, u.name", row -> new Member(row.getInt("id"),
                        row.getString("name"), row.getString("email"), Rows.choice(row, "role", Role.class)), workspaceId);
    }

    public void addMember(int workspaceId, int userId, Role role) {
        database.update("INSERT INTO workspace_members (workspace_id, user_id, role, joined_at) VALUES (?, ?, ?, ?)",
                workspaceId, userId, role, LocalDateTime.now());
    }

    public void changeRole(int workspaceId, int userId, Role role) {
        database.update("UPDATE workspace_members SET role = ? WHERE workspace_id = ? AND user_id = ?", role, workspaceId, userId);
    }

    public void removeMember(int workspaceId, int userId) {
        database.update("DELETE FROM workspace_members WHERE workspace_id = ? AND user_id = ?", workspaceId, userId);
    }

    public String getSetting(String name) {
        return database.queryOne("SELECT value FROM settings WHERE name = ?", row -> row.getString(1), name);
    }

    public void saveSetting(String name, String value) {
        database.update("INSERT INTO settings (name, value) VALUES (?, ?) ON CONFLICT (name) DO UPDATE SET value = excluded.value",
                name, value);
    }
}
