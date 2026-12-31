package com.contentvault.model;

/** A separate vault. Members only see content in workspaces they belong to. */
public class Workspace extends BaseEntity {

    private String name = "";
    private Role role = Role.OWNER;

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    /** The signed-in user's role here. */
    public Role getRole() { return role; }
    public void setRole(Role role) { this.role = role; }

    @Override
    public String toString() { return name; }
}
