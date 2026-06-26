package io.github.howtis.nestedmultipart;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PathTrackerTest {

    @Test
    void shouldReturnEmptyDotPathWhenNoSegments() {
        PathTracker tracker = new PathTracker();
        assertThat(tracker.toDotPath()).isEmpty();
        assertThat(tracker.isEmpty()).isTrue();
    }

    @Test
    void shouldBuildDotPathWithSingleSegment() {
        PathTracker tracker = new PathTracker();
        tracker.push("form");
        assertThat(tracker.toDotPath()).isEqualTo("form");
        assertThat(tracker.isEmpty()).isFalse();
    }

    @Test
    void shouldBuildDotPathWithMultipleSegments() {
        PathTracker tracker = new PathTracker();
        tracker.push("user");
        tracker.push("profile");
        tracker.push("avatar");
        assertThat(tracker.toDotPath()).isEqualTo("user.profile.avatar");
    }

    @Test
    void shouldRestorePathAfterPop() {
        PathTracker tracker = new PathTracker();
        tracker.push("a");
        tracker.push("b");
        tracker.push("c");
        assertThat(tracker.toDotPath()).isEqualTo("a.b.c");

        tracker.pop();
        assertThat(tracker.toDotPath()).isEqualTo("a.b");

        tracker.pop();
        assertThat(tracker.toDotPath()).isEqualTo("a");

        tracker.pop();
        assertThat(tracker.toDotPath()).isEmpty();
        assertThat(tracker.isEmpty()).isTrue();
    }

    @Test
    void shouldSimulateDfsTraversal() {
        PathTracker tracker = new PathTracker();

        // Enter "form"
        tracker.push("form");
        assertThat(tracker.toDotPath()).isEqualTo("form");
        // Enter "attachment"
        tracker.push("attachment");
        assertThat(tracker.toDotPath()).isEqualTo("form.attachment");
        // Exit "attachment"
        tracker.pop();
        // Enter "metadata"
        tracker.push("metadata");
        assertThat(tracker.toDotPath()).isEqualTo("form.metadata");
        // Exit "metadata"
        tracker.pop();
        // Exit "form"
        tracker.pop();
        assertThat(tracker.isEmpty()).isTrue();
    }

    @Test
    void shouldThrowWhenPoppingEmptyTracker() {
        PathTracker tracker = new PathTracker();
        assertThatThrownBy(tracker::pop)
                .isInstanceOf(java.util.NoSuchElementException.class);
    }

    @Test
    void shouldBuildIndexedPathWithSingleIndexedSegment() {
        PathTracker tracker = new PathTracker();
        tracker.push("attachments", 0);
        tracker.push("file");
        assertThat(tracker.toDotPath()).isEqualTo("attachments[0].file");
    }

    @Test
    void shouldBuildPathWithMultipleIndexedSegments() {
        PathTracker tracker = new PathTracker();
        tracker.push("items", 0);
        tracker.push("subAttachments", 1);
        tracker.push("file");
        assertThat(tracker.toDotPath()).isEqualTo("items[0].subAttachments[1].file");
    }

    @Test
    void shouldBuildMixedIndexedAndNonIndexedPath() {
        PathTracker tracker = new PathTracker();
        tracker.push("form");
        tracker.push("items", 2);
        tracker.push("data");
        assertThat(tracker.toDotPath()).isEqualTo("form.items[2].data");
    }

    @Test
    void shouldRestorePathAfterPopWithIndexedSegments() {
        PathTracker tracker = new PathTracker();
        tracker.push("items", 0);
        tracker.push("file");
        assertThat(tracker.toDotPath()).isEqualTo("items[0].file");

        tracker.pop();
        assertThat(tracker.toDotPath()).isEqualTo("items[0]");

        tracker.pop();
        assertThat(tracker.toDotPath()).isEmpty();
    }

    @Test
    void shouldBuildPathWithOnlyIndexedSegments() {
        PathTracker tracker = new PathTracker();
        tracker.push("a", 0);
        tracker.push("b", 1);
        assertThat(tracker.toDotPath()).isEqualTo("a[0].b[1]");
    }
}
