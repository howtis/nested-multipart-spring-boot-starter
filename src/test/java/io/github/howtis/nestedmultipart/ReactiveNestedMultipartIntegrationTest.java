package io.github.howtis.nestedmultipart;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.test.autoconfigure.web.reactive.AutoConfigureWebTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.codec.multipart.FilePart;
import org.springframework.test.web.reactive.server.WebTestClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.reactive.function.BodyInserters;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

@SpringBootTest(properties = "spring.main.web-application-type=reactive")
@AutoConfigureWebTestClient
class ReactiveNestedMultipartIntegrationTest {

    @Autowired
    private WebTestClient client;

    @SpringBootConfiguration
    @EnableAutoConfiguration
    @ComponentScan(
            basePackageClasses = ReactiveNestedMultipartIntegrationTest.class,
            useDefaultFilters = false,
            includeFilters = @ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE,
                    classes = TestController.class)
    )
    static class Config {
    }

    // --- DTOs with FilePart ---

    public static class Attachment {
        private FilePart file;
        private String description;

        public FilePart getFile() { return file; }
        public void setFile(FilePart file) { this.file = file; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
    }

    public static class PostForm {
        private String title;
        private Attachment attachment;

        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }
        public Attachment getAttachment() { return attachment; }
        public void setAttachment(Attachment attachment) { this.attachment = attachment; }
    }

    public static class C {
        private FilePart file;

        public FilePart getFile() { return file; }
        public void setFile(FilePart file) { this.file = file; }
    }

    public static class B {
        private C c;

        public C getC() { return c; }
        public void setC(C c) { this.c = c; }
    }

    public static class A {
        private B b;

        public B getB() { return b; }
        public void setB(B b) { this.b = b; }
    }

    public static class Item {
        private FilePart file;
        private String description;

        public FilePart getFile() { return file; }
        public void setFile(FilePart file) { this.file = file; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
    }

    public static class ItemListForm {
        private List<Item> items;

        public List<Item> getItems() { return items; }
        public void setItems(List<Item> items) { this.items = items; }
    }

    public static class SetItem {
        private FilePart file;

        public FilePart getFile() { return file; }
        public void setFile(FilePart file) { this.file = file; }
    }

    public static class SetItemForm {
        private Set<SetItem> items;

        public Set<SetItem> getItems() { return items; }
        public void setItems(Set<SetItem> items) { this.items = items; }
    }

    public static class MultiFileForm {
        private List<FilePart> images;

        public List<FilePart> getImages() { return images; }
        public void setImages(List<FilePart> images) { this.images = images; }
    }

    public static class MultiFileArrayForm {
        private FilePart[] files;

        public FilePart[] getFiles() { return files; }
        public void setFiles(FilePart[] files) { this.files = files; }
    }

    public static class MapForm {
        private Map<String, FilePart> documents;
        private String title;

        public Map<String, FilePart> getDocuments() { return documents; }
        public void setDocuments(Map<String, FilePart> documents) { this.documents = documents; }
        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }
    }

    public static class ArticleForm {
        private String title;
        private String tags;
        private FilePart thumb;

        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }
        public String getTags() { return tags; }
        public void setTags(String tags) { this.tags = tags; }
        public FilePart getThumb() { return thumb; }
        public void setThumb(FilePart thumb) { this.thumb = thumb; }
    }

    public static class OptionalFileForm {
        private Optional<FilePart> avatar;
        private Optional<FilePart> thumbnail;

        public Optional<FilePart> getAvatar() { return avatar; }
        public void setAvatar(Optional<FilePart> avatar) { this.avatar = avatar; }
        public Optional<FilePart> getThumbnail() { return thumbnail; }
        public void setThumbnail(Optional<FilePart> thumbnail) { this.thumbnail = thumbnail; }
    }

    public static class SubItem {
        private FilePart file;

        public FilePart getFile() { return file; }
        public void setFile(FilePart file) { this.file = file; }
    }

    public static class ListItem {
        private List<SubItem> subItems;

        public List<SubItem> getSubItems() { return subItems; }
        public void setSubItems(List<SubItem> subItems) { this.subItems = subItems; }
    }

    public static class NestedListForm {
        private List<ListItem> items;

        public List<ListItem> getItems() { return items; }
        public void setItems(List<ListItem> items) { this.items = items; }
    }

    public static class ArrayAttachment {
        private FilePart file;
        private String name;

        public FilePart getFile() { return file; }
        public void setFile(FilePart file) { this.file = file; }
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
    }

    public static class ArrayAttachmentForm {
        private ArrayAttachment[] attachments;

        public ArrayAttachment[] getAttachments() { return attachments; }
        public void setAttachments(ArrayAttachment[] attachments) { this.attachments = attachments; }
    }

    public static class MultiNestedForm {
        private A a;
        private Attachment attachment;

        public A getA() { return a; }
        public void setA(A a) { this.a = a; }
        public Attachment getAttachment() { return attachment; }
        public void setAttachment(Attachment attachment) { this.attachment = attachment; }
    }

    // --- Record DTOs with FilePart ---

    public record RecordAttachment(FilePart file, String description) {}

    public record RecordPostForm(String title, RecordAttachment attachment) {}

    public record RecordC(FilePart file) {}

    public record RecordB(RecordC c) {}

    public record RecordA(RecordB b) {}

    public record RecordItem(FilePart file, String description) {}

    public record RecordItemListForm(List<RecordItem> items) {}

    public record RecordSetItem(FilePart file) {}

    public record RecordSetItemForm(Set<RecordSetItem> items) {}

    public record RecordMultiFileForm(List<FilePart> images) {}

    public record RecordMultiFileArrayForm(FilePart[] files) {}

    public record RecordMapForm(Map<String, FilePart> documents, String title) {}

    public record RecordOptionalFileForm(Optional<FilePart> avatar, Optional<FilePart> thumbnail) {}

    public record RecordArticleForm(String title, String tags, FilePart thumb) {}

    // --- Validation DTOs ---

    public static class ValidatedReactiveAttachment {
        @jakarta.validation.constraints.NotNull
        private FilePart file;
        @jakarta.validation.constraints.Size(min = 1, max = 100)
        private String description;

        public FilePart getFile() { return file; }
        public void setFile(FilePart file) { this.file = file; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
    }

    public static class ValidatedReactivePostForm {
        @jakarta.validation.constraints.NotBlank
        private String title;
        @jakarta.validation.Valid
        private ValidatedReactiveAttachment attachment;

        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }
        public ValidatedReactiveAttachment getAttachment() { return attachment; }
        public void setAttachment(ValidatedReactiveAttachment attachment) { this.attachment = attachment; }
    }

    public record ValidatedReactiveRecordAttachment(
            @jakarta.validation.constraints.NotNull FilePart file,
            @jakarta.validation.constraints.Size(min = 1, max = 100) String description) {}

    public record ValidatedReactiveRecordPostForm(
            @jakarta.validation.constraints.NotBlank String title,
            @jakarta.validation.Valid ValidatedReactiveRecordAttachment attachment) {}

    public static class ValidatedReactiveEmailForm {
        @jakarta.validation.constraints.Email
        private String email;
        @jakarta.validation.constraints.Min(18)
        @jakarta.validation.constraints.Max(120)
        private int age;

        public String getEmail() { return email; }
        public void setEmail(String email) { this.email = email; }
        public int getAge() { return age; }
        public void setAge(int age) { this.age = age; }
    }

    // --- Test Controller ---

    @RestController
    static class TestController {

        @PostMapping("/test-2depth")
        ResponseEntity<Map<String, Object>> submitPostForm(@NestedMultipart PostForm form) {
            return ResponseEntity.ok(Map.of(
                    "title", form.getTitle() != null ? form.getTitle() : "",
                    "hasFile", form.getAttachment() != null && form.getAttachment().getFile() != null
            ));
        }

        @PostMapping("/test-3depth")
        ResponseEntity<Map<String, Object>> submitThreeDepth(@NestedMultipart A a) {
            boolean hasFile = a.getB() != null
                    && a.getB().getC() != null
                    && a.getB().getC().getFile() != null;
            return ResponseEntity.ok(Map.of("hasFile", hasFile));
        }

        @PostMapping("/test-with-requestparam")
        ResponseEntity<Map<String, Object>> submitWithRequestParam(
                @NestedMultipart PostForm form,
                @RequestParam("tag") String tag) {
            String title = form.getTitle() != null ? form.getTitle() : "";
            return ResponseEntity.ok(Map.of(
                    "title", title + ":" + tag,
                    "hasFile", form.getAttachment() != null && form.getAttachment().getFile() != null
            ));
        }

        @PostMapping("/test-list")
        ResponseEntity<Map<String, Object>> submitItemList(@NestedMultipart ItemListForm form) {
            int fileCount = 0;
            if (form.getItems() != null) {
                for (Item item : form.getItems()) {
                    if (item != null && item.getFile() != null) {
                        fileCount++;
                    }
                }
            }
            return ResponseEntity.ok(Map.of("fileCount", fileCount));
        }

        @PostMapping("/test-multifile-list")
        ResponseEntity<Map<String, Object>> submitMultiFileList(@NestedMultipart MultiFileForm form) {
            int fileCount = form.getImages() != null ? form.getImages().size() : 0;
            return ResponseEntity.ok(Map.of("fileCount", fileCount));
        }

        @PostMapping("/test-multifile-array")
        ResponseEntity<Map<String, Object>> submitMultiFileArray(@NestedMultipart MultiFileArrayForm form) {
            int fileCount = form.getFiles() != null ? form.getFiles().length : 0;
            return ResponseEntity.ok(Map.of("fileCount", fileCount));
        }

        @PostMapping("/test-set")
        ResponseEntity<Map<String, Object>> submitSet(@NestedMultipart SetItemForm form) {
            int fileCount = 0;
            if (form.getItems() != null) {
                for (SetItem item : form.getItems()) {
                    if (item != null && item.getFile() != null) {
                        fileCount++;
                    }
                }
            }
            return ResponseEntity.ok(Map.of("fileCount", fileCount));
        }

        @PostMapping("/test-map")
        ResponseEntity<Map<String, Object>> submitMap(@NestedMultipart MapForm form) {
            int fileCount = 0;
            if (form.getDocuments() != null) {
                fileCount = form.getDocuments().size();
            }
            return ResponseEntity.ok(Map.of(
                    "title", form.getTitle() != null ? form.getTitle() : "",
                    "fileCount", fileCount
            ));
        }

        @PostMapping("/test-json-merge")
        ResponseEntity<Map<String, Object>> submitJsonMerge(@NestedMultipart ArticleForm form) {
            return ResponseEntity.ok(Map.of(
                    "title", form.getTitle() != null ? form.getTitle() : "",
                    "tags", form.getTags() != null ? form.getTags() : "",
                    "hasThumb", form.getThumb() != null
            ));
        }

        @PostMapping("/test-optional")
        ResponseEntity<Map<String, Object>> submitOptional(@NestedMultipart OptionalFileForm form) {
            return ResponseEntity.ok(Map.of(
                    "hasAvatar", form.getAvatar() != null && form.getAvatar().isPresent(),
                    "hasThumbnail", form.getThumbnail() != null && form.getThumbnail().isPresent()
            ));
        }

        @PostMapping("/test-nested-list")
        ResponseEntity<Map<String, Object>> submitNestedList(@NestedMultipart NestedListForm form) {
            int fileCount = 0;
            if (form.getItems() != null) {
                for (ListItem item : form.getItems()) {
                    if (item != null && item.getSubItems() != null) {
                        for (SubItem sub : item.getSubItems()) {
                            if (sub != null && sub.getFile() != null) {
                                fileCount++;
                            }
                        }
                    }
                }
            }
            return ResponseEntity.ok(Map.of("fileCount", fileCount));
        }

        @PostMapping("/test-array-dto")
        ResponseEntity<Map<String, Object>> submitArrayDto(@NestedMultipart ArrayAttachmentForm form) {
            int fileCount = 0;
            if (form.getAttachments() != null) {
                for (ArrayAttachment a : form.getAttachments()) {
                    if (a != null && a.getFile() != null) {
                        fileCount++;
                    }
                }
            }
            return ResponseEntity.ok(Map.of("fileCount", fileCount));
        }

        @PostMapping("/test-custom-prefix")
        ResponseEntity<Map<String, Object>> submitCustomPrefix(@NestedMultipart("data") PostForm form) {
            return ResponseEntity.ok(Map.of(
                    "title", form.getTitle() != null ? form.getTitle() : "",
                    "hasFile", form.getAttachment() != null && form.getAttachment().getFile() != null
            ));
        }

        @PostMapping("/test-multi-nested")
        ResponseEntity<Map<String, Object>> submitMultiNested(@NestedMultipart MultiNestedForm form) {
            boolean file1 = form.getA() != null
                    && form.getA().getB() != null
                    && form.getA().getB().getC() != null
                    && form.getA().getB().getC().getFile() != null;
            boolean file2 = form.getAttachment() != null
                    && form.getAttachment().getFile() != null;
            return ResponseEntity.ok(Map.of("fileCount", (file1 ? 1 : 0) + (file2 ? 1 : 0)));
        }

        // --- Record endpoints ---

        @PostMapping("/test-record-flat")
        ResponseEntity<Map<String, Object>> submitRecordFlat(@NestedMultipart RecordPostForm form) {
            return ResponseEntity.ok(Map.of(
                    "title", form.title() != null ? form.title() : "",
                    "hasFile", form.attachment() != null && form.attachment().file() != null
            ));
        }

        @PostMapping("/test-record-2depth")
        ResponseEntity<Map<String, Object>> submitRecord2Depth(@NestedMultipart RecordPostForm form) {
            return ResponseEntity.ok(Map.of(
                    "title", form.title() != null ? form.title() : "",
                    "description", form.attachment() != null && form.attachment().description() != null
                            ? form.attachment().description() : "",
                    "hasFile", form.attachment() != null && form.attachment().file() != null
            ));
        }

        @PostMapping("/test-record-3depth")
        ResponseEntity<Map<String, Object>> submitRecord3Depth(@NestedMultipart RecordA a) {
            boolean hasFile = a.b() != null
                    && a.b().c() != null
                    && a.b().c().file() != null;
            return ResponseEntity.ok(Map.of("hasFile", hasFile));
        }

        @PostMapping("/test-record-list")
        ResponseEntity<Map<String, Object>> submitRecordItemList(@NestedMultipart RecordItemListForm form) {
            int fileCount = 0;
            if (form.items() != null) {
                for (RecordItem item : form.items()) {
                    if (item != null && item.file() != null) {
                        fileCount++;
                    }
                }
            }
            return ResponseEntity.ok(Map.of("fileCount", fileCount));
        }

        @PostMapping("/test-record-set")
        ResponseEntity<Map<String, Object>> submitRecordSet(@NestedMultipart RecordSetItemForm form) {
            int fileCount = 0;
            if (form.items() != null) {
                for (RecordSetItem item : form.items()) {
                    if (item != null && item.file() != null) {
                        fileCount++;
                    }
                }
            }
            return ResponseEntity.ok(Map.of("fileCount", fileCount));
        }

        @PostMapping("/test-record-multifile-list")
        ResponseEntity<Map<String, Object>> submitRecordMultiFileList(@NestedMultipart RecordMultiFileForm form) {
            int fileCount = form.images() != null ? form.images().size() : 0;
            return ResponseEntity.ok(Map.of("fileCount", fileCount));
        }

        @PostMapping("/test-record-multifile-array")
        ResponseEntity<Map<String, Object>> submitRecordMultiFileArray(@NestedMultipart RecordMultiFileArrayForm form) {
            int fileCount = form.files() != null ? form.files().length : 0;
            return ResponseEntity.ok(Map.of("fileCount", fileCount));
        }

        @PostMapping("/test-record-map")
        ResponseEntity<Map<String, Object>> submitRecordMap(@NestedMultipart RecordMapForm form) {
            int fileCount = form.documents() != null ? form.documents().size() : 0;
            return ResponseEntity.ok(Map.of(
                    "title", form.title() != null ? form.title() : "",
                    "fileCount", fileCount
            ));
        }

        @PostMapping("/test-record-optional")
        ResponseEntity<Map<String, Object>> submitRecordOptional(@NestedMultipart RecordOptionalFileForm form) {
            return ResponseEntity.ok(Map.of(
                    "hasAvatar", form.avatar() != null && form.avatar().isPresent(),
                    "hasThumbnail", form.thumbnail() != null && form.thumbnail().isPresent()
            ));
        }

        @PostMapping("/test-record-json-merge")
        ResponseEntity<Map<String, Object>> submitRecordJsonMerge(@NestedMultipart RecordArticleForm form) {
            return ResponseEntity.ok(Map.of(
                    "title", form.title() != null ? form.title() : "",
                    "tags", form.tags() != null ? form.tags() : "",
                    "hasThumb", form.thumb() != null
            ));
        }

        @PostMapping("/test-record-custom-prefix")
        ResponseEntity<Map<String, Object>> submitRecordCustomPrefix(
                @NestedMultipart("data") RecordPostForm form) {
            return ResponseEntity.ok(Map.of(
                    "title", form.title() != null ? form.title() : "",
                    "hasFile", form.attachment() != null && form.attachment().file() != null
            ));
        }

        @PostMapping("/test-record-with-requestparam")
        ResponseEntity<Map<String, Object>> submitRecordWithRequestParam(
                @NestedMultipart RecordPostForm form,
                @RequestParam("tag") String tag) {
            String title = form.title() != null ? form.title() : "";
            return ResponseEntity.ok(Map.of(
                    "title", title + ":" + tag,
                    "hasFile", form.attachment() != null && form.attachment().file() != null
            ));
        }

        // --- Kotlin data class endpoints ---

        @PostMapping("/test-data-flat")
        ResponseEntity<Map<String, Object>> submitDataFlat(@NestedMultipart ReactiveDataPostForm form) {
            return ResponseEntity.ok(Map.of(
                    "title", form.getTitle() != null ? form.getTitle() : "",
                    "hasFile", form.getAttachment() != null && form.getAttachment().getFile() != null
            ));
        }

        @PostMapping("/test-data-2depth")
        ResponseEntity<Map<String, Object>> submitData2Depth(@NestedMultipart ReactiveDataPostForm form) {
            return ResponseEntity.ok(Map.of(
                    "title", form.getTitle() != null ? form.getTitle() : "",
                    "description", form.getAttachment() != null && form.getAttachment().getDescription() != null
                            ? form.getAttachment().getDescription() : "",
                    "hasFile", form.getAttachment() != null && form.getAttachment().getFile() != null
            ));
        }

        @PostMapping("/test-data-3depth")
        ResponseEntity<Map<String, Object>> submitData3Depth(@NestedMultipart ReactiveDataA a) {
            boolean hasFile = a.getB() != null
                    && a.getB().getC() != null
                    && a.getB().getC().getFile() != null;
            return ResponseEntity.ok(Map.of("hasFile", hasFile));
        }

        @PostMapping("/test-data-list")
        ResponseEntity<Map<String, Object>> submitDataItemList(@NestedMultipart ReactiveDataItemListForm form) {
            int fileCount = 0;
            if (form.getItems() != null) {
                for (ReactiveDataItem item : form.getItems()) {
                    if (item != null && item.getFile() != null) {
                        fileCount++;
                    }
                }
            }
            return ResponseEntity.ok(Map.of("fileCount", fileCount));
        }

        @PostMapping("/test-data-set")
        ResponseEntity<Map<String, Object>> submitDataSet(@NestedMultipart ReactiveDataSetItemForm form) {
            int fileCount = 0;
            if (form.getItems() != null) {
                for (ReactiveDataSetItem item : form.getItems()) {
                    if (item != null && item.getFile() != null) {
                        fileCount++;
                    }
                }
            }
            return ResponseEntity.ok(Map.of("fileCount", fileCount));
        }

        @PostMapping("/test-data-multifile-list")
        ResponseEntity<Map<String, Object>> submitDataMultiFileList(@NestedMultipart ReactiveDataMultiFileForm form) {
            int fileCount = form.getImages() != null ? form.getImages().size() : 0;
            return ResponseEntity.ok(Map.of("fileCount", fileCount));
        }

        @PostMapping("/test-data-multifile-array")
        ResponseEntity<Map<String, Object>> submitDataMultiFileArray(@NestedMultipart ReactiveDataMultiFileArrayForm form) {
            int fileCount = form.getFiles() != null ? form.getFiles().length : 0;
            return ResponseEntity.ok(Map.of("fileCount", fileCount));
        }

        @PostMapping("/test-data-map")
        ResponseEntity<Map<String, Object>> submitDataMap(@NestedMultipart ReactiveDataMapForm form) {
            int fileCount = form.getDocuments() != null ? form.getDocuments().size() : 0;
            return ResponseEntity.ok(Map.of(
                    "title", form.getTitle() != null ? form.getTitle() : "",
                    "fileCount", fileCount
            ));
        }

        @PostMapping("/test-data-optional")
        ResponseEntity<Map<String, Object>> submitDataOptional(@NestedMultipart ReactiveDataOptionalFileForm form) {
            return ResponseEntity.ok(Map.of(
                    "hasAvatar", form.getAvatar() != null && form.getAvatar().isPresent(),
                    "hasThumbnail", form.getThumbnail() != null && form.getThumbnail().isPresent()
            ));
        }

        @PostMapping("/test-data-json-merge")
        ResponseEntity<Map<String, Object>> submitDataJsonMerge(@NestedMultipart ReactiveDataArticleForm form) {
            return ResponseEntity.ok(Map.of(
                    "title", form.getTitle() != null ? form.getTitle() : "",
                    "tags", form.getTags() != null ? form.getTags() : "",
                    "hasThumb", form.getThumb() != null
            ));
        }

        @PostMapping("/test-data-custom-prefix")
        ResponseEntity<Map<String, Object>> submitDataCustomPrefix(
                @NestedMultipart("data") ReactiveDataPostForm form) {
            return ResponseEntity.ok(Map.of(
                    "title", form.getTitle() != null ? form.getTitle() : "",
                    "hasFile", form.getAttachment() != null && form.getAttachment().getFile() != null
            ));
        }

        @PostMapping("/test-data-with-requestparam")
        ResponseEntity<Map<String, Object>> submitDataWithRequestParam(
                @NestedMultipart ReactiveDataPostForm form,
                @RequestParam("tag") String tag) {
            String title = form.getTitle() != null ? form.getTitle() : "";
            return ResponseEntity.ok(Map.of(
                    "title", title + ":" + tag,
                    "hasFile", form.getAttachment() != null && form.getAttachment().getFile() != null
            ));
        }

        // --- Validation endpoints ---

        @PostMapping("/test-validated-bean")
        ResponseEntity<Map<String, Object>> submitValidatedBean(
                @jakarta.validation.Valid @NestedMultipart ValidatedReactivePostForm form) {
            return ResponseEntity.ok(Map.of("title", form.getTitle()));
        }

        @PostMapping("/test-validated-record")
        ResponseEntity<Map<String, Object>> submitValidatedRecord(
                @jakarta.validation.Valid @NestedMultipart ValidatedReactiveRecordPostForm form) {
            return ResponseEntity.ok(Map.of("title", form.title()));
        }

        @PostMapping("/test-unvalidated-bean")
        ResponseEntity<Map<String, Object>> submitUnvalidatedBean(
                @NestedMultipart ValidatedReactivePostForm form) {
            return ResponseEntity.ok(Map.of("title", form.getTitle() != null ? form.getTitle() : ""));
        }

        @PostMapping("/test-validated-bean-nested")
        ResponseEntity<Map<String, Object>> submitValidatedBeanNested(
                @jakarta.validation.Valid @NestedMultipart ValidatedReactivePostForm form) {
            return ResponseEntity.ok(Map.of(
                    "title", form.getTitle(),
                    "hasFile", form.getAttachment() != null && form.getAttachment().getFile() != null
            ));
        }

        @PostMapping("/test-validated-email")
        ResponseEntity<Map<String, Object>> submitValidatedEmail(
                @jakarta.validation.Valid @NestedMultipart ValidatedReactiveEmailForm form) {
            return ResponseEntity.ok(Map.of(
                    "email", form.getEmail(),
                    "age", form.getAge()
            ));
        }
    }

    // --- Helper methods ---

    private static ByteArrayResource fileResource(String filename, byte[] content) {
        return new ByteArrayResource(content) {
            @Override
            public String getFilename() {
                return filename;
            }
        };
    }

    private static ByteArrayResource jsonResource(String json) {
        return new ByteArrayResource(json.getBytes()) {
            @Override
            public String getFilename() {
                return "blob";
            }
        };
    }

    // --- Bean tests ---

    @Test
    void shouldBindTwoDepthNestedDto() {
        client.post().uri("/test-2depth")
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(BodyInserters.fromMultipartData("form.title", "My Post")
                        .with("form.attachment.file", fileResource("test.txt", "hello".getBytes())))
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.title").isEqualTo("My Post")
                .jsonPath("$.hasFile").isEqualTo(true);
    }

    @Test
    void shouldCoexistWithRequestParam() {
        client.post().uri("/test-with-requestparam?tag=important")
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(BodyInserters.fromMultipartData("form.title", "My Post")
                        .with("form.attachment.file", fileResource("test.txt", "hello".getBytes())))
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.title").isEqualTo("My Post:important")
                .jsonPath("$.hasFile").isEqualTo(true);
    }

    @Test
    void shouldBindListWithFilesAndTextFields() {
        client.post().uri("/test-list")
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(BodyInserters.fromMultipartData("form.items[0].file", fileResource("a.txt", "a".getBytes()))
                        .with("form.items[1].file", fileResource("b.txt", "b".getBytes()))
                        .with("form.items[0].description", "First")
                        .with("form.items[1].description", "Second"))
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.fileCount").isEqualTo(2);
    }

    @Test
    void shouldBindThreeDepthNestedDto() {
        client.post().uri("/test-3depth")
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(BodyInserters.fromMultipartData("a.b.c.file", fileResource("deep.txt", "deep".getBytes())))
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.hasFile").isEqualTo(true);
    }

    @Test
    void shouldBindListOfFilePartDirect() {
        client.post().uri("/test-multifile-list")
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(BodyInserters.fromMultipartData("form.images", fileResource("a.txt", "a".getBytes()))
                        .with("form.images", fileResource("b.txt", "b".getBytes())))
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.fileCount").isEqualTo(2);
    }

    @Test
    void shouldBindFilePartArrayDirect() {
        client.post().uri("/test-multifile-array")
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(BodyInserters.fromMultipartData("form.files", fileResource("a.txt", "a".getBytes()))
                        .with("form.files", fileResource("b.txt", "b".getBytes())))
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.fileCount").isEqualTo(2);
    }

    @Test
    void shouldBindSetWithFiles() {
        client.post().uri("/test-set")
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(BodyInserters.fromMultipartData("form.items[0].file", fileResource("a.txt", "a".getBytes()))
                        .with("form.items[1].file", fileResource("b.txt", "b".getBytes())))
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.fileCount").isEqualTo(2);
    }

    @Test
    void shouldBindJsonPartFields() {
        String json = "{\"title\":\"Hello World\",\"tags\":\"java,spring\"}";
        HttpHeaders jsonHeaders = new HttpHeaders();
        jsonHeaders.setContentType(MediaType.APPLICATION_JSON);
        client.post().uri("/test-json-merge")
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(BodyInserters.fromMultipartData("form",
                        new HttpEntity<>(jsonResource(json), jsonHeaders)))
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.title").isEqualTo("Hello World")
                .jsonPath("$.tags").isEqualTo("java,spring")
                .jsonPath("$.hasThumb").isEqualTo(false);
    }

    @Test
    void shouldMergeJsonPartWithFilePart() {
        String json = "{\"title\":\"Hello World\",\"tags\":\"java,spring\"}";
        HttpHeaders jsonHeaders = new HttpHeaders();
        jsonHeaders.setContentType(MediaType.APPLICATION_JSON);
        client.post().uri("/test-json-merge")
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(BodyInserters.fromMultipartData("form",
                        new HttpEntity<>(jsonResource(json), jsonHeaders))
                        .with("form.thumb", fileResource("thumb.png", "fake-image".getBytes())))
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.title").isEqualTo("Hello World")
                .jsonPath("$.tags").isEqualTo("java,spring")
                .jsonPath("$.hasThumb").isEqualTo(true);
    }

    @Test
    void shouldBindMapWithMultipleKeysAndTextField() {
        client.post().uri("/test-map")
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(BodyInserters.fromMultipartData("form.documents[contract]",
                        fileResource("contract.pdf", "c".getBytes()))
                        .with("form.documents[id]", fileResource("id.jpg", "i".getBytes()))
                        .with("form.title", "My Form"))
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.title").isEqualTo("My Form")
                .jsonPath("$.fileCount").isEqualTo(2);
    }

    @Test
    void shouldBindOptionalWithFilePresent() {
        client.post().uri("/test-optional")
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(BodyInserters.fromMultipartData("form.avatar", fileResource("avatar.png", "a".getBytes())))
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.hasAvatar").isEqualTo(true)
                .jsonPath("$.hasThumbnail").isEqualTo(false);
    }

    @Test
    void shouldBindOptionalBothPresentAndAbsent() {
        client.post().uri("/test-optional")
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(BodyInserters.fromMultipartData("form.avatar", fileResource("avatar.png", "a".getBytes()))
                        .with("form.thumbnail", fileResource("thumb.png", "t".getBytes())))
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.hasAvatar").isEqualTo(true)
                .jsonPath("$.hasThumbnail").isEqualTo(true);
    }

    @Test
    void shouldBindNestedListWithinList() {
        client.post().uri("/test-nested-list")
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(BodyInserters.fromMultipartData("form.items[0].subItems[0].file",
                        fileResource("a.txt", "a".getBytes()))
                        .with("form.items[0].subItems[1].file", fileResource("b.txt", "b".getBytes()))
                        .with("form.items[1].subItems[0].file", fileResource("c.txt", "c".getBytes())))
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.fileCount").isEqualTo(3);
    }

    @Test
    void shouldHandleDiscontinuousListIndices() {
        client.post().uri("/test-list")
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(BodyInserters.fromMultipartData("form.items[0].file", fileResource("a.txt", "a".getBytes()))
                        .with("form.items[2].file", fileResource("c.txt", "c".getBytes()))
                        .with("form.items[0].description", "First")
                        .with("form.items[2].description", "Third"))
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.fileCount").isEqualTo(2);
    }

    @Test
    void shouldBindArrayOfNestedDtos() {
        client.post().uri("/test-array-dto")
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(BodyInserters.fromMultipartData("form.attachments[0].file",
                        fileResource("a.txt", "a".getBytes()))
                        .with("form.attachments[1].file", fileResource("b.txt", "b".getBytes()))
                        .with("form.attachments[0].name", "Doc A")
                        .with("form.attachments[1].name", "Doc B"))
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.fileCount").isEqualTo(2);
    }

    @Test
    void shouldBindWithCustomAnnotationPrefix() {
        client.post().uri("/test-custom-prefix")
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(BodyInserters.fromMultipartData("data.title", "Custom")
                        .with("data.attachment.file", fileResource("test.txt", "hello".getBytes())))
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.title").isEqualTo("Custom")
                .jsonPath("$.hasFile").isEqualTo(true);
    }

    @Test
    void shouldHandleNoMatchingFilesGracefully() {
        client.post().uri("/test-2depth")
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(BodyInserters.fromMultipartData("form.title", "No File"))
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.title").isEqualTo("No File")
                .jsonPath("$.hasFile").isEqualTo(false);
    }

    @Test
    void shouldBindMultipleNestedDtoFields() {
        client.post().uri("/test-multi-nested")
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(BodyInserters.fromMultipartData("form.a.b.c.file", fileResource("deep.txt", "deep".getBytes()))
                        .with("form.attachment.file", fileResource("attach.txt", "attach".getBytes())))
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.fileCount").isEqualTo(2);
    }

    // --- Record tests ---

    @Test
    void shouldBindFlatRecordWithTextAndFile() {
        client.post().uri("/test-record-flat")
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(BodyInserters.fromMultipartData("form.title", "My Post")
                        .with("form.attachment.file", fileResource("test.txt", "hello".getBytes())))
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.title").isEqualTo("My Post")
                .jsonPath("$.hasFile").isEqualTo(true);
    }

    @Test
    void shouldBindTwoDepthNestedRecord() {
        client.post().uri("/test-record-2depth")
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(BodyInserters.fromMultipartData("form.title", "Record Title")
                        .with("form.attachment.description", "My Desc")
                        .with("form.attachment.file", fileResource("test.txt", "hello".getBytes())))
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.title").isEqualTo("Record Title")
                .jsonPath("$.description").isEqualTo("My Desc")
                .jsonPath("$.hasFile").isEqualTo(true);
    }

    @Test
    void shouldBindThreeDepthNestedRecord() {
        client.post().uri("/test-record-3depth")
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(BodyInserters.fromMultipartData("a.b.c.file", fileResource("deep.txt", "deep".getBytes())))
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.hasFile").isEqualTo(true);
    }

    @Test
    void shouldBindRecordWithListOfRecords() {
        client.post().uri("/test-record-list")
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(BodyInserters.fromMultipartData("form.items[0].file", fileResource("a.txt", "a".getBytes()))
                        .with("form.items[1].file", fileResource("b.txt", "b".getBytes()))
                        .with("form.items[0].description", "First")
                        .with("form.items[1].description", "Second"))
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.fileCount").isEqualTo(2);
    }

    @Test
    void shouldBindRecordWithSetOfRecords() {
        client.post().uri("/test-record-set")
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(BodyInserters.fromMultipartData("form.items[0].file", fileResource("a.txt", "a".getBytes()))
                        .with("form.items[1].file", fileResource("b.txt", "b".getBytes())))
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.fileCount").isEqualTo(2);
    }

    @Test
    void shouldBindRecordWithListOfFilePart() {
        client.post().uri("/test-record-multifile-list")
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(BodyInserters.fromMultipartData("form.images", fileResource("a.txt", "a".getBytes()))
                        .with("form.images", fileResource("b.txt", "b".getBytes())))
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.fileCount").isEqualTo(2);
    }

    @Test
    void shouldBindRecordWithFilePartArray() {
        client.post().uri("/test-record-multifile-array")
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(BodyInserters.fromMultipartData("form.files", fileResource("a.txt", "a".getBytes()))
                        .with("form.files", fileResource("b.txt", "b".getBytes())))
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.fileCount").isEqualTo(2);
    }

    @Test
    void shouldBindRecordWithMapOfFilePart() {
        client.post().uri("/test-record-map")
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(BodyInserters.fromMultipartData("form.documents[contract]",
                        fileResource("contract.pdf", "c".getBytes()))
                        .with("form.documents[id]", fileResource("id.jpg", "i".getBytes()))
                        .with("form.title", "Record Map"))
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.title").isEqualTo("Record Map")
                .jsonPath("$.fileCount").isEqualTo(2);
    }

    @Test
    void shouldBindRecordWithOptionalPresentAndAbsent() {
        client.post().uri("/test-record-optional")
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(BodyInserters.fromMultipartData("form.avatar", fileResource("avatar.png", "a".getBytes())))
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.hasAvatar").isEqualTo(true)
                .jsonPath("$.hasThumbnail").isEqualTo(false);
    }

    @Test
    void shouldBindRecordWithJsonMerge() {
        String json = "{\"title\":\"Hello Record\",\"tags\":\"java,record\"}";
        HttpHeaders jsonHeaders = new HttpHeaders();
        jsonHeaders.setContentType(MediaType.APPLICATION_JSON);
        client.post().uri("/test-record-json-merge")
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(BodyInserters.fromMultipartData("form",
                        new HttpEntity<>(jsonResource(json), jsonHeaders)))
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.title").isEqualTo("Hello Record")
                .jsonPath("$.tags").isEqualTo("java,record")
                .jsonPath("$.hasThumb").isEqualTo(false);
    }

    @Test
    void shouldBindRecordWithJsonMergeAndFilePart() {
        String json = "{\"title\":\"Hello Record\",\"tags\":\"java,record\"}";
        HttpHeaders jsonHeaders = new HttpHeaders();
        jsonHeaders.setContentType(MediaType.APPLICATION_JSON);
        client.post().uri("/test-record-json-merge")
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(BodyInserters.fromMultipartData("form",
                        new HttpEntity<>(jsonResource(json), jsonHeaders))
                        .with("form.thumb", fileResource("thumb.png", "fake-image".getBytes())))
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.title").isEqualTo("Hello Record")
                .jsonPath("$.tags").isEqualTo("java,record")
                .jsonPath("$.hasThumb").isEqualTo(true);
    }

    @Test
    void shouldBindRecordWithCustomPrefix() {
        client.post().uri("/test-record-custom-prefix")
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(BodyInserters.fromMultipartData("data.title", "Custom")
                        .with("data.attachment.file", fileResource("test.txt", "hello".getBytes())))
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.title").isEqualTo("Custom")
                .jsonPath("$.hasFile").isEqualTo(true);
    }

    @Test
    void shouldCoexistRecordWithRequestParam() {
        client.post().uri("/test-record-with-requestparam?tag=important")
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(BodyInserters.fromMultipartData("form.title", "My Post")
                        .with("form.attachment.file", fileResource("test.txt", "hello".getBytes())))
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.title").isEqualTo("My Post:important")
                .jsonPath("$.hasFile").isEqualTo(true);
    }

    @Test
    void shouldHandleNoMatchingFilesForRecord() {
        client.post().uri("/test-record-flat")
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(BodyInserters.fromMultipartData("form.title", "No File"))
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.title").isEqualTo("No File")
                .jsonPath("$.hasFile").isEqualTo(false);
    }

    // --- Kotlin data class tests ---

    @Test
    void shouldBindDataClassFlat() {
        client.post().uri("/test-data-flat")
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(BodyInserters.fromMultipartData("form.title", "Data Post")
                        .with("form.attachment.file", fileResource("test.txt", "hello".getBytes())))
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.title").isEqualTo("Data Post")
                .jsonPath("$.hasFile").isEqualTo(true);
    }

    @Test
    void shouldBindDataClass2Depth() {
        client.post().uri("/test-data-2depth")
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(BodyInserters.fromMultipartData("form.title", "Data Post")
                        .with("form.attachment.file", fileResource("test.txt", "hello".getBytes()))
                        .with("form.attachment.description", "A file description"))
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.title").isEqualTo("Data Post")
                .jsonPath("$.description").isEqualTo("A file description")
                .jsonPath("$.hasFile").isEqualTo(true);
    }

    @Test
    void shouldBindDataClass3Depth() {
        client.post().uri("/test-data-3depth")
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(BodyInserters.fromMultipartData("a.b.c.file",
                        fileResource("deep.txt", "deep".getBytes())))
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.hasFile").isEqualTo(true);
    }

    @Test
    void shouldBindDataClassListOfRecords() {
        client.post().uri("/test-data-list")
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(BodyInserters.fromMultipartData("form.items[0].description", "First")
                        .with("form.items[0].file", fileResource("a.txt", "a".getBytes()))
                        .with("form.items[1].description", "Second")
                        .with("form.items[1].file", fileResource("b.txt", "b".getBytes())))
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.fileCount").isEqualTo(2);
    }

    @Test
    void shouldBindDataClassSetOfRecords() {
        client.post().uri("/test-data-set")
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(BodyInserters.fromMultipartData("form.items[0].file",
                        fileResource("a.txt", "a".getBytes()))
                        .with("form.items[1].file", fileResource("b.txt", "b".getBytes())))
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.fileCount").isEqualTo(2);
    }

    @Test
    void shouldBindDataClassListOfFilePart() {
        client.post().uri("/test-data-multifile-list")
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(BodyInserters.fromMultipartData("form.images", fileResource("a.txt", "a".getBytes()))
                        .with("form.images", fileResource("b.txt", "b".getBytes())))
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.fileCount").isEqualTo(2);
    }

    @Test
    void shouldBindDataClassFilePartArray() {
        client.post().uri("/test-data-multifile-array")
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(BodyInserters.fromMultipartData("form.files", fileResource("a.txt", "a".getBytes()))
                        .with("form.files", fileResource("b.txt", "b".getBytes())))
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.fileCount").isEqualTo(2);
    }

    @Test
    void shouldBindDataClassMapOfFilePart() {
        client.post().uri("/test-data-map")
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(BodyInserters.fromMultipartData("form.documents[contract]",
                        fileResource("contract.pdf", "c".getBytes()))
                        .with("form.documents[id]", fileResource("id.jpg", "i".getBytes()))
                        .with("form.title", "Data Map"))
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.title").isEqualTo("Data Map")
                .jsonPath("$.fileCount").isEqualTo(2);
    }

    @Test
    void shouldBindDataClassOptionalPresentAndAbsent() {
        client.post().uri("/test-data-optional")
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(BodyInserters.fromMultipartData("form.avatar",
                        fileResource("avatar.png", "a".getBytes())))
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.hasAvatar").isEqualTo(true)
                .jsonPath("$.hasThumbnail").isEqualTo(false);
    }

    @Test
    void shouldBindDataClassJsonMerge() {
        String json = "{\"title\":\"Hello Data\",\"tags\":\"kotlin,data\"}";
        HttpHeaders jsonHeaders = new HttpHeaders();
        jsonHeaders.setContentType(MediaType.APPLICATION_JSON);
        client.post().uri("/test-data-json-merge")
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(BodyInserters.fromMultipartData("form",
                        new HttpEntity<>(jsonResource(json), jsonHeaders)))
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.title").isEqualTo("Hello Data")
                .jsonPath("$.tags").isEqualTo("kotlin,data")
                .jsonPath("$.hasThumb").isEqualTo(false);
    }

    @Test
    void shouldBindDataClassJsonMergeAndFilePart() {
        String json = "{\"title\":\"Hello Data\",\"tags\":\"kotlin,data\"}";
        HttpHeaders jsonHeaders = new HttpHeaders();
        jsonHeaders.setContentType(MediaType.APPLICATION_JSON);
        client.post().uri("/test-data-json-merge")
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(BodyInserters.fromMultipartData("form",
                        new HttpEntity<>(jsonResource(json), jsonHeaders))
                        .with("form.thumb", fileResource("thumb.png", "fake-image".getBytes())))
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.title").isEqualTo("Hello Data")
                .jsonPath("$.tags").isEqualTo("kotlin,data")
                .jsonPath("$.hasThumb").isEqualTo(true);
    }

    @Test
    void shouldBindDataClassWithCustomPrefix() {
        client.post().uri("/test-data-custom-prefix")
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(BodyInserters.fromMultipartData("data.title", "Custom")
                        .with("data.attachment.file", fileResource("test.txt", "hello".getBytes())))
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.title").isEqualTo("Custom")
                .jsonPath("$.hasFile").isEqualTo(true);
    }

    @Test
    void shouldCoexistDataClassWithRequestParam() {
        client.post().uri("/test-data-with-requestparam?tag=important")
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(BodyInserters.fromMultipartData("form.title", "My Post")
                        .with("form.attachment.file", fileResource("test.txt", "hello".getBytes())))
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.title").isEqualTo("My Post:important")
                .jsonPath("$.hasFile").isEqualTo(true);
    }

    @Test
    void shouldHandleNoMatchingFilesForDataClass() {
        client.post().uri("/test-data-flat")
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(BodyInserters.fromMultipartData("form.title", "No File"))
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.title").isEqualTo("No File")
                .jsonPath("$.hasFile").isEqualTo(false);
    }

    // --- Validation tests ---

    @Test
    void shouldReturn400WhenValidatedBeanTitleIsBlank() {
        client.post().uri("/test-validated-bean")
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(BodyInserters.fromMultipartData("form.title", ""))
                .exchange()
                .expectStatus().isBadRequest();
    }

    @Test
    void shouldReturn400WhenValidatedBeanMissingFile() {
        // ValidatedReactiveAttachment is created by the file injector, so @NotNull on file fails
        client.post().uri("/test-validated-bean")
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(BodyInserters.fromMultipartData("form.title", "Valid Title"))
                .exchange()
                .expectStatus().isBadRequest();
    }

    @Test
    void shouldReturn400WhenValidatedRecordTitleIsBlank() {
        client.post().uri("/test-validated-record")
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(BodyInserters.fromMultipartData("form.title", ""))
                .exchange()
                .expectStatus().isBadRequest();
    }

    @Test
    void shouldReturn200WhenValidatedRecordIsValid() {
        client.post().uri("/test-validated-record")
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(BodyInserters.fromMultipartData("form.title", "Valid Record")
                        .with("form.attachment.file", fileResource("test.txt", "hello".getBytes()))
                        .with("form.attachment.description", "A valid description"))
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.title").isEqualTo("Valid Record");
    }

    @Test
    void shouldReturn200WhenNoValidAnnotationEvenIfInvalid() {
        client.post().uri("/test-unvalidated-bean")
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(BodyInserters.fromMultipartData("form.title", ""))
                .exchange()
                .expectStatus().isOk();
    }

    @Test
    void shouldReturn400WhenNestedValidatedAttachmentHasNullFile() {
        // ValidatedReactiveAttachment is created by the file injector, so @NotNull on file fails
        client.post().uri("/test-validated-bean-nested")
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(BodyInserters.fromMultipartData("form.title", "Test"))
                .exchange()
                .expectStatus().isBadRequest();
    }

    @Test
    void shouldReturn200WhenNestedValidatedIsValid() {
        client.post().uri("/test-validated-bean-nested")
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(BodyInserters.fromMultipartData("form.title", "Test")
                        .with("form.attachment.file", fileResource("test.txt", "hello".getBytes()))
                        .with("form.attachment.description", "A valid description"))
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.title").isEqualTo("Test")
                .jsonPath("$.hasFile").isEqualTo(true);
    }

    @Test
    void shouldReturn400WhenEmailAndAgeInvalid() {
        client.post().uri("/test-validated-email")
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(BodyInserters.fromMultipartData("form.email", "not-an-email")
                        .with("form.age", "15"))
                .exchange()
                .expectStatus().isBadRequest();
    }

    @Test
    void shouldReturn200WhenEmailAndAgeValid() {
        client.post().uri("/test-validated-email")
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(BodyInserters.fromMultipartData("form.email", "user@example.com")
                        .with("form.age", "25"))
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.email").isEqualTo("user@example.com")
                .jsonPath("$.age").isEqualTo(25);
    }

    @Test
    void shouldReturn400WhenNestedDescriptionTooLong() {
        String longDesc = "a".repeat(101);
        client.post().uri("/test-validated-bean-nested")
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(BodyInserters.fromMultipartData("form.title", "Test")
                        .with("form.attachment.file", fileResource("test.txt", "hello".getBytes()))
                        .with("form.attachment.description", longDesc))
                .exchange()
                .expectStatus().isBadRequest();
    }
}
