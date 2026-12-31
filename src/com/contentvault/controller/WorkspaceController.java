package com.contentvault.controller;

import java.util.List;

import com.contentvault.model.Member;
import com.contentvault.model.Role;
import com.contentvault.model.User;
import com.contentvault.model.Workspace;
import com.contentvault.util.ValidationException;
import com.contentvault.util.Validator;

/** Manages workspaces and who can use them. */
public class WorkspaceController extends Controller {

    WorkspaceController(AppContext app) {
        super(app);
    }

    public List<Workspace> getWorkspaces() {
        return app.getUserDao().findWorkspaces(userId());
    }

    /** Opens another workspace. The caller has to rebuild the window afterwards. */
    public void open(Workspace workspace) {
        for (Workspace own : getWorkspaces()) {
            if (own.getId() == workspace.getId()) {
                app.openWorkspace(own);
                return;
            }
        }
        throw new ValidationException("workspace", "You no longer have access to that workspace");
    }

    public Workspace create(String name) {
        Workspace workspace = new Workspace();
        workspace.setName(checkName(name));
        inTransaction(() -> app.getUserDao().insertWorkspace(workspace, userId()));
        return workspace;
    }

    public void rename(String name) {
        requireOwner();
        Workspace workspace = model().getWorkspace();
        String clean = checkName(name);
        String before = workspace.getName();
        inTransaction(() -> {
            workspace.setName(clean);
            workspace.touch();
            app.getUserDao().renameWorkspace(workspace);
        }, () -> workspace.setName(before));
        model().fireChanged();
    }

    private static String checkName(String name) {
        Validator validator = new Validator();
        String clean = validator.required(name, "name", "Workspace name", 80);
        validator.throwIfInvalid();
        return clean;
    }

    public List<Member> getMembers() {
        return app.getUserDao().findMembers(workspaceId());
    }

    /** Adds someone who already has an account on this computer. */
    public void addMember(String email, Role role) {
        requireOwner();
        Validator validator = new Validator();
        String clean = validator.email(email, "email");
        validator.throwIfInvalid();
        User user = app.getUserDao().findByEmail(clean);
        if (user == null) {
            throw new ValidationException("email", "No account on this computer uses that email. They need to create one first.");
        }
        for (Member member : getMembers()) {
            if (member.userId() == user.getId()) {
                throw new ValidationException("email", member.name() + " is already a member");
            }
        }
        app.getUserDao().addMember(workspaceId(), user.getId(), role);
    }

    public void changeRole(Member member, Role role) {
        requireOwner();
        if (role != Role.OWNER) {
            requireAnotherOwner(member);
        }
        app.getUserDao().changeRole(workspaceId(), member.userId(), role);
        if (member.userId() == userId()) {
            model().getWorkspace().setRole(role);
            model().fireChanged();
        }
    }

    public void removeMember(Member member) {
        requireOwner();
        requireAnotherOwner(member);
        app.getUserDao().removeMember(workspaceId(), member.userId());
    }

    /** Without this check a workspace could end up with nobody able to manage it. */
    private void requireAnotherOwner(Member member) {
        if (member.role() != Role.OWNER) {
            return;
        }
        long owners = getMembers().stream().filter(other -> other.role() == Role.OWNER).count();
        if (owners < 2) {
            throw new ValidationException("role", "A workspace needs at least one owner. Make someone else an owner first.");
        }
    }
}
