package com.contentvault.structure;

/** Something the user did that can be taken back. */
public interface Change {

    /** Short description for the Undo message, such as "Moved 3 ideas to the trash". */
    String getDescription();

    void undo();

    void redo();
}
