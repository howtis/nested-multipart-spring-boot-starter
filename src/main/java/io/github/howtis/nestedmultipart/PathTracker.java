package io.github.howtis.nestedmultipart;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * Accumulates and restores the current dot-path during DFS traversal of a DTO
 * tree. Each field entry pushes a segment onto the stack; each exit pops it.
 * {@link #toDotPath()} produces the current full path (e.g.,
 * {@code "user.profile.avatar"}).
 */
public class PathTracker {

    private final Deque<String> segments = new ArrayDeque<>();

    /**
     * Enter a field, push its name onto the segment stack.
     */
    public void push(String segment) {
        segments.addLast(segment);
    }

    /**
     * Exit a field, pop the last segment from the stack.
     */
    public void pop() {
        segments.removeLast();
    }

    /**
     * Build the current dot-path from the accumulated segments.
     */
    public String toDotPath() {
        return String.join(".", segments);
    }

    /**
     * Whether the segment stack is empty (no field has been entered yet).
     */
    public boolean isEmpty() {
        return segments.isEmpty();
    }
}
