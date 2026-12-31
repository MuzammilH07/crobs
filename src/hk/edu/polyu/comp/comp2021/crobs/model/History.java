package hk.edu.polyu.comp.comp2021.crobs.model;

import java.util.ArrayDeque;
import java.util.Deque;

/** The undo and redo stacks. Running a new command empties the redo stack. */
final class History {
    private final Deque<Change> undoable = new ArrayDeque<>();
    private final Deque<Change> redoable = new ArrayDeque<>();

    /**
     * Records a newly executed command and forgets everything that could have been redone.
     *
     * @param change the command that just ran
     */
    void record(Change change) {
        undoable.push(change);
        redoable.clear();
    }

    /**
     * Looks at the command that undo would reverse.
     *
     * @return the most recent command, or null if there is none
     */
    Change peekUndo() {
        return undoable.peek();
    }

    /**
     * Looks at the command that redo would repeat.
     *
     * @return the most recently undone command, or null if there is none
     */
    Change peekRedo() {
        return redoable.peek();
    }

    /** Moves the most recent command from the undo stack to the redo stack. */
    void markUndone() {
        redoable.push(undoable.pop());
    }

    /** Moves the most recently undone command back to the undo stack. */
    void markRedone() {
        undoable.push(redoable.pop());
    }
}
