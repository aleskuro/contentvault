package com.contentvault.model;

/** A named set of filters that can be applied again with one click. */
public class SavedView extends BaseEntity {

    /** Which screen the filters belong to. */
    public enum Scope { IDEAS, SEARCH }

    private Scope scope = Scope.IDEAS;
    private String name = "";
    private String query = "";

    public Scope getScope() { return scope; }
    public void setScope(Scope scope) { this.scope = scope; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    /** The filters as text, written and read by {@link IdeaFilter}. */
    public String getQuery() { return query; }
    public void setQuery(String query) { this.query = query; }
}
