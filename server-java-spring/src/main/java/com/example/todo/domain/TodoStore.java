package com.example.todo.domain;

import java.util.List;

/** What the use cases need from storage. The data layer implements it; the domain never knows how. */
public interface TodoStore {

    /**
     * Give each change the next revision, in order, and let it replace the to-do with the same id.
     *
     * <p>All of them or none, and other requests cannot take the same revisions. Returns the stored to-dos and the
     * latest revision after them.
     */
    Changes apply(List<TodoChange> changes);

    /**
     * Every to-do with a revision greater than {@code revision}, ordered by revision, deleted ones included, and the
     * latest revision, read at the same moment.
     */
    Changes changesSince(long revision);
}
