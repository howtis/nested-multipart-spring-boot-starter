package io.github.howtis.nestedmultipart;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.mock.web.MockMultipartHttpServletRequest;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.multipart.MultipartRequest;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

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

    // --- List/Collection DTOs ---

    public static class Item {
        private MultipartFile file;
        private String description;

        public MultipartFile getFile() { return file; }
        public String getDescription() { return description; }
    }

    public static class ItemListForm {
        private List<Item> items;

        public List<Item> getItems() { return items; }
    }

    public static class AttachmentArrayForm {
        private Attachment[] attachments;

        public Attachment[] getAttachments() { return attachments; }
    }

    public static class InnerList {
        private List<InnerItem> subItems;

        public List<InnerItem> getSubItems() { return subItems; }
    }

    public static class InnerItem {
        private MultipartFile file;

        public MultipartFile getFile() { return file; }
    }

    public static class OuterWithList {
        private InnerList inner;

        public InnerList getInner() { return inner; }
    }

    // --- Direct List<MultipartFile> / MultipartFile[] DTOs ---

    public static class MultiFileForm {
        private List<MultipartFile> images;

        public List<MultipartFile> getImages() { return images; }
    }

    public static class MultiFileArrayForm {
        private MultipartFile[] files;

        public MultipartFile[] getFiles() { return files; }
    }

    // --- Set DTOs ---

    public static class SetItem {
        private MultipartFile file;

        public MultipartFile getFile() { return file; }
    }

    public static class SetItemForm {
        private Set<SetItem> items;

        public Set<SetItem> getItems() { return items; }
    }

    // --- Optional DTOs ---

    public static class OptionalFileForm {
        private Optional<MultipartFile> avatar;
        private Optional<MultipartFile> thumbnail;

        public Optional<MultipartFile> getAvatar() { return avatar; }
        public Optional<MultipartFile> getThumbnail() { return thumbnail; }
    }

    // --- Map DTOs ---

    public static class MapForm {
        private Map<String, MultipartFile> documents;

        public Map<String, MultipartFile> getDocuments() { return documents; }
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

    @Test
    void shouldInjectFileIntoListItem() {
        MockMultipartHttpServletRequest request = new MockMultipartHttpServletRequest();
        MockMultipartFile mockFile = new MockMultipartFile(
                "form.items[0].file", "item.txt", "text/plain", "item".getBytes());
        request.addFile(mockFile);

        ItemListForm form = new ItemListForm();

        PathTracker tracker = new PathTracker();
        tracker.push("form");
        injector.inject(form, request, tracker);

        assertThat(form.getItems()).isNotNull();
        assertThat(form.getItems()).hasSize(1);
        assertThat(form.getItems().get(0).getFile()).isNotNull();
        assertThat(form.getItems().get(0).getFile().getOriginalFilename()).isEqualTo("item.txt");
    }

    @Test
    void shouldInjectFileIntoMultipleListItems() {
        MockMultipartHttpServletRequest request = new MockMultipartHttpServletRequest();
        request.addFile(new MockMultipartFile(
                "form.items[0].file", "a.txt", "text/plain", "a".getBytes()));
        request.addFile(new MockMultipartFile(
                "form.items[1].file", "b.txt", "text/plain", "b".getBytes()));

        ItemListForm form = new ItemListForm();

        PathTracker tracker = new PathTracker();
        tracker.push("form");
        injector.inject(form, request, tracker);

        assertThat(form.getItems()).hasSize(2);
        assertThat(form.getItems().get(0).getFile().getOriginalFilename()).isEqualTo("a.txt");
        assertThat(form.getItems().get(1).getFile().getOriginalFilename()).isEqualTo("b.txt");
    }

    @Test
    void shouldHandleDiscontinuousListIndicesWithNullPadding() {
        MockMultipartHttpServletRequest request = new MockMultipartHttpServletRequest();
        request.addFile(new MockMultipartFile(
                "form.items[0].file", "a.txt", "text/plain", "a".getBytes()));
        request.addFile(new MockMultipartFile(
                "form.items[2].file", "c.txt", "text/plain", "c".getBytes()));

        ItemListForm form = new ItemListForm();

        PathTracker tracker = new PathTracker();
        tracker.push("form");
        injector.inject(form, request, tracker);

        assertThat(form.getItems()).hasSize(3);
        assertThat(form.getItems().get(0).getFile()).isNotNull();
        assertThat(form.getItems().get(0).getFile().getOriginalFilename()).isEqualTo("a.txt");
        assertThat(form.getItems().get(1)).isNull(); // null padding
        assertThat(form.getItems().get(2).getFile()).isNotNull();
        assertThat(form.getItems().get(2).getFile().getOriginalFilename()).isEqualTo("c.txt");
    }

    @Test
    void shouldReusePass1ListElements() {
        MockMultipartHttpServletRequest request = new MockMultipartHttpServletRequest();
        request.addFile(new MockMultipartFile(
                "form.items[0].file", "a.txt", "text/plain", "a".getBytes()));

        ItemListForm form = new ItemListForm();
        // Simulate Pass 1: DataBinder created elements with description
        form.items = new ArrayList<>();
        Item item0 = new Item();
        item0.description = "from-pass1";
        form.items.add(item0);
        form.items.add(new Item()); // item[1] has no file, no description

        PathTracker tracker = new PathTracker();
        tracker.push("form");
        injector.inject(form, request, tracker);

        // item[0] should retain Pass 1 description and have file injected
        assertThat(form.getItems().get(0).getDescription()).isEqualTo("from-pass1");
        assertThat(form.getItems().get(0).getFile()).isNotNull();
        // item[1] was from Pass 1 but has no file, should remain
        assertThat(form.getItems().get(1).getFile()).isNull();
    }

    @Test
    void shouldInjectFileIntoArrayElements() {
        MockMultipartHttpServletRequest request = new MockMultipartHttpServletRequest();
        request.addFile(new MockMultipartFile(
                "form.attachments[0].file", "a.txt", "text/plain", "a".getBytes()));
        request.addFile(new MockMultipartFile(
                "form.attachments[1].file", "b.txt", "text/plain", "b".getBytes()));

        AttachmentArrayForm form = new AttachmentArrayForm();

        PathTracker tracker = new PathTracker();
        tracker.push("form");
        injector.inject(form, request, tracker);

        assertThat(form.getAttachments()).hasSize(2);
        assertThat(form.getAttachments()[0].getFile().getOriginalFilename()).isEqualTo("a.txt");
        assertThat(form.getAttachments()[1].getFile().getOriginalFilename()).isEqualTo("b.txt");
    }

    @Test
    void shouldHandleNestedListWithinList() {
        MockMultipartHttpServletRequest request = new MockMultipartHttpServletRequest();
        request.addFile(new MockMultipartFile(
                "outer.inner.subItems[0].file", "nested.txt", "text/plain", "nested".getBytes()));

        OuterWithList outer = new OuterWithList();

        PathTracker tracker = new PathTracker();
        tracker.push("outer");
        injector.inject(outer, request, tracker);

        assertThat(outer.getInner()).isNotNull();
        assertThat(outer.getInner().getSubItems()).hasSize(1);
        assertThat(outer.getInner().getSubItems().get(0).getFile()).isNotNull();
        assertThat(outer.getInner().getSubItems().get(0).getFile().getOriginalFilename())
                .isEqualTo("nested.txt");
    }

    @Test
    void shouldSkipListOfNonTraversableElements() {
        MockMultipartHttpServletRequest request = new MockMultipartHttpServletRequest();
        // List<String> should be skipped (Pass 1 handles it)

        // Create a DTO with List<String> - this is handled in the test class
        class StringListForm {
            private List<String> tags;
            private MultipartFile file;
            public List<String> getTags() { return tags; }
            public MultipartFile getFile() { return file; }
        }

        request.addFile(new MockMultipartFile(
                "form.file", "test.txt", "text/plain", "test".getBytes()));

        StringListForm form = new StringListForm();
        PathTracker tracker = new PathTracker();
        tracker.push("form");
        injector.inject(form, request, tracker);

        // file should be injected, List<String> should be untouched
        assertThat(form.getFile()).isNotNull();
        assertThat(form.getTags()).isNull();
    }

    @Test
    void shouldBindListOfMultipartFileDirect() {
        MockMultipartHttpServletRequest request = new MockMultipartHttpServletRequest();
        request.addFile(new MockMultipartFile(
                "form.images", "a.txt", "text/plain", "a".getBytes()));
        request.addFile(new MockMultipartFile(
                "form.images", "b.txt", "text/plain", "b".getBytes()));

        MultiFileForm form = new MultiFileForm();

        PathTracker tracker = new PathTracker();
        tracker.push("form");
        injector.inject(form, request, tracker);

        assertThat(form.getImages()).isNotNull();
        assertThat(form.getImages()).hasSize(2);
        assertThat(form.getImages().get(0).getOriginalFilename()).isEqualTo("a.txt");
        assertThat(form.getImages().get(1).getOriginalFilename()).isEqualTo("b.txt");
    }

    @Test
    void shouldBindMultipartFileArrayDirect() {
        MockMultipartHttpServletRequest request = new MockMultipartHttpServletRequest();
        request.addFile(new MockMultipartFile(
                "form.files", "a.txt", "text/plain", "a".getBytes()));
        request.addFile(new MockMultipartFile(
                "form.files", "b.txt", "text/plain", "b".getBytes()));

        MultiFileArrayForm form = new MultiFileArrayForm();

        PathTracker tracker = new PathTracker();
        tracker.push("form");
        injector.inject(form, request, tracker);

        assertThat(form.getFiles()).isNotNull();
        assertThat(form.getFiles()).hasSize(2);
        assertThat(form.getFiles()[0].getOriginalFilename()).isEqualTo("a.txt");
        assertThat(form.getFiles()[1].getOriginalFilename()).isEqualTo("b.txt");
    }

    @Test
    void shouldInjectFileIntoSetItems() {
        MockMultipartHttpServletRequest request = new MockMultipartHttpServletRequest();
        request.addFile(new MockMultipartFile(
                "form.items[0].file", "a.txt", "text/plain", "a".getBytes()));
        request.addFile(new MockMultipartFile(
                "form.items[1].file", "b.txt", "text/plain", "b".getBytes()));

        SetItemForm form = new SetItemForm();
        form.items = new LinkedHashSet<>();

        PathTracker tracker = new PathTracker();
        tracker.push("form");
        injector.inject(form, request, tracker);

        assertThat(form.getItems()).hasSize(2);
        List<SetItem> itemList = new ArrayList<>(form.getItems());
        assertThat(itemList.get(0).getFile()).isNotNull();
        assertThat(itemList.get(0).getFile().getOriginalFilename()).isEqualTo("a.txt");
        assertThat(itemList.get(1).getFile()).isNotNull();
        assertThat(itemList.get(1).getFile().getOriginalFilename()).isEqualTo("b.txt");
    }

    @Test
    void shouldSetOptionalWithFileWhenPresent() {
        MockMultipartHttpServletRequest request = new MockMultipartHttpServletRequest();
        request.addFile(new MockMultipartFile(
                "form.avatar", "avatar.png", "image/png", "img".getBytes()));

        OptionalFileForm form = new OptionalFileForm();

        PathTracker tracker = new PathTracker();
        tracker.push("form");
        injector.inject(form, request, tracker);

        assertThat(form.getAvatar()).isPresent();
        assertThat(form.getAvatar().get().getOriginalFilename()).isEqualTo("avatar.png");
    }

    @Test
    void shouldSetOptionalEmptyWhenFileAbsent() {
        MockMultipartHttpServletRequest request = new MockMultipartHttpServletRequest();

        OptionalFileForm form = new OptionalFileForm();

        PathTracker tracker = new PathTracker();
        tracker.push("form");
        injector.inject(form, request, tracker);

        assertThat(form.getAvatar()).isEmpty();
    }

    @Test
    void shouldBindMapWithSingleKey() {
        MockMultipartHttpServletRequest request = new MockMultipartHttpServletRequest();
        request.addFile(new MockMultipartFile(
                "form.documents[contract]", "contract.pdf",
                "application/pdf", "content".getBytes()));

        MapForm form = new MapForm();

        PathTracker tracker = new PathTracker();
        tracker.push("form");
        injector.inject(form, request, tracker);

        assertThat(form.getDocuments()).isNotNull();
        assertThat(form.getDocuments()).hasSize(1);
        assertThat(form.getDocuments()).containsKey("contract");
        assertThat(form.getDocuments().get("contract").getOriginalFilename())
                .isEqualTo("contract.pdf");
    }

    @Test
    void shouldBindMapWithMultipleKeys() {
        MockMultipartHttpServletRequest request = new MockMultipartHttpServletRequest();
        request.addFile(new MockMultipartFile(
                "form.documents[contract]", "contract.pdf",
                "application/pdf", "c".getBytes()));
        request.addFile(new MockMultipartFile(
                "form.documents[id]", "id.jpg",
                "image/jpeg", "i".getBytes()));

        MapForm form = new MapForm();

        PathTracker tracker = new PathTracker();
        tracker.push("form");
        injector.inject(form, request, tracker);

        assertThat(form.getDocuments()).isNotNull();
        assertThat(form.getDocuments()).hasSize(2);
        assertThat(form.getDocuments()).containsKeys("contract", "id");
        assertThat(form.getDocuments().get("contract").getOriginalFilename())
                .isEqualTo("contract.pdf");
        assertThat(form.getDocuments().get("id").getOriginalFilename())
                .isEqualTo("id.jpg");
    }

    @Test
    void shouldBindEmptyMapWhenNoFiles() {
        MockMultipartHttpServletRequest request = new MockMultipartHttpServletRequest();

        MapForm form = new MapForm();

        PathTracker tracker = new PathTracker();
        tracker.push("form");
        injector.inject(form, request, tracker);

        assertThat(form.getDocuments()).isNotNull();
        assertThat(form.getDocuments()).isEmpty();
    }

    @Test
    void shouldHandleMixedOptionalFields() {
        MockMultipartHttpServletRequest request = new MockMultipartHttpServletRequest();
        request.addFile(new MockMultipartFile(
                "form.avatar", "avatar.png", "image/png", "img".getBytes()));
        // thumbnail has no file

        OptionalFileForm form = new OptionalFileForm();

        PathTracker tracker = new PathTracker();
        tracker.push("form");
        injector.inject(form, request, tracker);

        assertThat(form.getAvatar()).isPresent();
        assertThat(form.getAvatar().get().getOriginalFilename()).isEqualTo("avatar.png");
        assertThat(form.getThumbnail()).isEmpty();
    }
}
