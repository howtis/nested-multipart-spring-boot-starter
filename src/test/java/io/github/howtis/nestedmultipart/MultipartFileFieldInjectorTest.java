package io.github.howtis.nestedmultipart;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.mock.web.MockMultipartHttpServletRequest;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.multipart.MultipartRequest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MultipartFileFieldInjectorTest {

    private final MultipartFileFieldInjector injector = new MultipartFileFieldInjector();

    // --- 2-depth DTOs ---

    public static class Attachment {
        private MultipartFile file;
        private String description;

        public MultipartFile getFile() { return file; }
        public String getDescription() { return description; }
    }

    public static class PostForm {
        private String title;
        private Attachment attachment;

        public String getTitle() { return title; }
        public Attachment getAttachment() { return attachment; }
    }

    // --- 3-depth DTOs ---

    public static class C {
        private MultipartFile file;

        public MultipartFile getFile() { return file; }
    }

    public static class B {
        private C c;
        private String name;

        public C getC() { return c; }
        public String getName() { return name; }
    }

    public static class A {
        private B b;

        public B getB() { return b; }
    }

    // --- Circular reference DTOs ---

    public static class Node {
        private Node next;
        private MultipartFile file;

        public Node getNext() { return next; }
        public MultipartFile getFile() { return file; }
    }

    // --- Tests ---

    @Test
    void shouldInjectFileIntoTwoDepthNestedDto() {
        MockMultipartHttpServletRequest request = new MockMultipartHttpServletRequest();
        MockMultipartFile mockFile = new MockMultipartFile(
                "form.attachment.file", "test.txt", "text/plain", "hello".getBytes());
        request.addFile(mockFile);

        PostForm form = new PostForm();
        form.attachment = new Attachment();

        PathTracker tracker = new PathTracker();
        tracker.push("form");
        injector.inject(form, request, tracker);

        assertThat(form.getAttachment().getFile()).isNotNull();
        assertThat(form.getAttachment().getFile().getOriginalFilename()).isEqualTo("test.txt");
    }

    @Test
    void shouldInjectFileIntoThreeDepthNestedDto() {
        MockMultipartHttpServletRequest request = new MockMultipartHttpServletRequest();
        MockMultipartFile mockFile = new MockMultipartFile(
                "a.b.c.file", "deep.txt", "text/plain", "deep".getBytes());
        request.addFile(mockFile);

        A a = new A();

        PathTracker tracker = new PathTracker();
        tracker.push("a");
        injector.inject(a, request, tracker);

        assertThat(a.getB()).isNotNull();
        assertThat(a.getB().getC()).isNotNull();
        assertThat(a.getB().getC().getFile()).isNotNull();
        assertThat(a.getB().getC().getFile().getOriginalFilename()).isEqualTo("deep.txt");
    }

    @Test
    void shouldNotInjectWhenFileNotFound() {
        MockMultipartHttpServletRequest request = new MockMultipartHttpServletRequest();

        PostForm form = new PostForm();
        form.attachment = new Attachment();

        PathTracker tracker = new PathTracker();
        tracker.push("form");
        injector.inject(form, request, tracker);

        assertThat(form.getAttachment().getFile()).isNull();
    }

    @Test
    void shouldDetectCircularReference() {
        MockMultipartHttpServletRequest request = new MockMultipartHttpServletRequest();

        Node node1 = new Node();
        Node node2 = new Node();
        node1.next = node2;
        node2.next = node1; // circular

        PathTracker tracker = new PathTracker();
        tracker.push("node");
        assertThatThrownBy(() -> injector.inject(node1, request, tracker))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Circular reference");
    }

    @Test
    void shouldSkipPrimitiveAndStringFields() {
        MockMultipartHttpServletRequest request = new MockMultipartHttpServletRequest();

        PostForm form = new PostForm();
        form.attachment = new Attachment();
        form.attachment.description = "should not be overwritten";

        PathTracker tracker = new PathTracker();
        tracker.push("form");
        injector.inject(form, request, tracker);

        // String field should be untouched
        assertThat(form.getAttachment().getDescription()).isEqualTo("should not be overwritten");
    }
}
