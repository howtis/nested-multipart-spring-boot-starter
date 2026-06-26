package io.github.howtis.nestedmultipart;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.stream.Collectors;

/**
 * Accumulates and restores the current dot-path during DFS traversal of a DTO
 * tree. Each field entry pushes a segment onto the stack; each exit pops it.
 * {@link #toDotPath()} produces the current full path (e.g.,
 * {@code "user.profile.avatar"}).
 */
public class PathTracker {

    private final Deque<Segment> segments = new ArrayDeque<>();

    /**
     * Enter a field, push its name onto the segment stack (no index).
     */
    public void push(String segment) {
        segments.addLast(Segment.of(segment));
    }

    /**
     * Enter a field at a specific index, push its name and index onto the segment stack.
     */
    public void push(String name, int index) {
        segments.addLast(Segment.of(name, index));
    }

    /**
     * Exit a field, pop the last segment from the stack.
     */
    public void pop() {
        segments.removeLast();
    }

    /**
     * Build the current dot-path from the accumulated segments.
     * Indexed segments produce {@code name[index]}, others produce {@code name}.
     */
    public String toDotPath() {
        return segments.stream()
                .map(s -> s.hasIndex() ? s.name() + "[" + s.index() + "]" : s.name())
                .collect(Collectors.joining("."));
    }

    /**
     * Whether the segment stack is empty (no field has been entered yet).
     */
    public boolean isEmpty() {
        return segments.isEmpty();
    }

    private record Segment(String name, int index, boolean hasIndex) {
        static Segment of(String name) {
            return new Segment(name, -1, false);
        }

        static Segment of(String name, int index) {
            return new Segment(name, index, true);
        }
    }
}
