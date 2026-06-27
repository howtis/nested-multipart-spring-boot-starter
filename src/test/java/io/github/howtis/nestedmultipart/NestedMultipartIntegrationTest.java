package io.github.howtis.nestedmultipart;

import jakarta.servlet.ServletException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertThrows;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class NestedMultipartIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    // --- DTOs ---

    public static class Attachment {
        private MultipartFile file;
        private String description;

        public MultipartFile getFile() { return file; }
        public void setFile(MultipartFile file) { this.file = file; }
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
        private MultipartFile file;

        public MultipartFile getFile() { return file; }
        public void setFile(MultipartFile file) { this.file = file; }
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
        private MultipartFile file;
        private String description;

        public MultipartFile getFile() { return file; }
        public void setFile(MultipartFile file) { this.file = file; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
    }

    public static class ItemListForm {
        private List<Item> items;

        public List<Item> getItems() { return items; }
        public void setItems(List<Item> items) { this.items = items; }
    }

    public static class SetItem {
        private MultipartFile file;

        public MultipartFile getFile() { return file; }
        public void setFile(MultipartFile file) { this.file = file; }
    }

    public static class SetItemForm {
        private java.util.Set<SetItem> items;

        public java.util.Set<SetItem> getItems() { return items; }
        public void setItems(java.util.Set<SetItem> items) { this.items = items; }
    }

    public static class MultiFileForm {
        private List<MultipartFile> images;

        public List<MultipartFile> getImages() { return images; }
        public void setImages(List<MultipartFile> images) { this.images = images; }
    }

    public static class MultiFileArrayForm {
        private MultipartFile[] files;

        public MultipartFile[] getFiles() { return files; }
        public void setFiles(MultipartFile[] files) { this.files = files; }
    }

    public static class MapForm {
        private Map<String, MultipartFile> documents;
        private String title;

        public Map<String, MultipartFile> getDocuments() { return documents; }
        public void setDocuments(Map<String, MultipartFile> documents) { this.documents = documents; }
        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }
    }

    public static class MetadataForm {
        private Map<String, String> metadata;

        public Map<String, String> getMetadata() { return metadata; }
        public void setMetadata(Map<String, String> metadata) { this.metadata = metadata; }
    }

    public static class ArticleForm {
        private String title;
        private String tags;
        private MultipartFile thumb;

        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }
        public String getTags() { return tags; }
        public void setTags(String tags) { this.tags = tags; }
        public MultipartFile getThumb() { return thumb; }
        public void setThumb(MultipartFile thumb) { this.thumb = thumb; }
    }

    public static class OptionalFileForm {
        private Optional<MultipartFile> avatar;
        private Optional<MultipartFile> thumbnail;

        public Optional<MultipartFile> getAvatar() { return avatar; }
        public void setAvatar(Optional<MultipartFile> avatar) { this.avatar = avatar; }
        public Optional<MultipartFile> getThumbnail() { return thumbnail; }
        public void setThumbnail(Optional<MultipartFile> thumbnail) { this.thumbnail = thumbnail; }
    }

    public static class SubItem {
        private MultipartFile file;

        public MultipartFile getFile() { return file; }
        public void setFile(MultipartFile file) { this.file = file; }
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
        private MultipartFile file;
        private String name;

        public MultipartFile getFile() { return file; }
        public void setFile(MultipartFile file) { this.file = file; }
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

    // --- Record DTOs ---

    public record RecordAttachment(MultipartFile file, String description) {}

    public record RecordPostForm(String title, RecordAttachment attachment) {}

    public record RecordC(MultipartFile file) {}

    public record RecordB(RecordC c) {}

    public record RecordA(RecordB b) {}

    public record RecordItem(MultipartFile file, String description) {}

    public record RecordItemListForm(List<RecordItem> items) {}

    public record RecordSetItem(MultipartFile file) {}

    public record RecordSetItemForm(Set<RecordSetItem> items) {}

    public record RecordMultiFileForm(List<MultipartFile> images) {}

    public record RecordMultiFileArrayForm(MultipartFile[] files) {}

    public record RecordMapForm(Map<String, MultipartFile> documents, String title) {}

    public record RecordOptionalFileForm(Optional<MultipartFile> avatar, Optional<MultipartFile> thumbnail) {}

    public record RecordArticleForm(String title, String tags, MultipartFile thumb) {}

    // --- Validation DTOs ---

    public static class ValidatedAttachment {
        @jakarta.validation.constraints.NotNull
        private MultipartFile file;
        @jakarta.validation.constraints.Size(min = 1, max = 100)
        private String description;

        public MultipartFile getFile() { return file; }
        public void setFile(MultipartFile file) { this.file = file; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
    }

    public static class ValidatedPostForm {
        @jakarta.validation.constraints.NotBlank
        private String title;
        @jakarta.validation.Valid
        private ValidatedAttachment attachment;

        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }
        public ValidatedAttachment getAttachment() { return attachment; }
        public void setAttachment(ValidatedAttachment attachment) { this.attachment = attachment; }
    }

    public record ValidatedRecordAttachment(
            @jakarta.validation.constraints.NotNull MultipartFile file,
            @jakarta.validation.constraints.Size(min = 1, max = 100) String description) {}

    public record ValidatedRecordPostForm(
            @jakarta.validation.constraints.NotBlank String title,
            @jakarta.validation.Valid ValidatedRecordAttachment attachment) {}

    public static class ValidatedEmailForm {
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

    @SpringBootApplication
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

        @PostMapping("/test-map-text")
        ResponseEntity<Map<String, Object>> submitMapText(@NestedMultipart MetadataForm form) {
            int size = form.getMetadata() != null ? form.getMetadata().size() : 0;
            return ResponseEntity.ok(Map.of("size", size));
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
        ResponseEntity<Map<String, Object>> submitDataFlat(@NestedMultipart DataPostForm form) {
            return ResponseEntity.ok(Map.of(
                    "title", form.getTitle() != null ? form.getTitle() : "",
                    "hasFile", form.getAttachment() != null && form.getAttachment().getFile() != null
            ));
        }

        @PostMapping("/test-data-2depth")
        ResponseEntity<Map<String, Object>> submitData2Depth(@NestedMultipart DataPostForm form) {
            return ResponseEntity.ok(Map.of(
                    "title", form.getTitle() != null ? form.getTitle() : "",
                    "description", form.getAttachment() != null && form.getAttachment().getDescription() != null
                            ? form.getAttachment().getDescription() : "",
                    "hasFile", form.getAttachment() != null && form.getAttachment().getFile() != null
            ));
        }

        @PostMapping("/test-data-3depth")
        ResponseEntity<Map<String, Object>> submitData3Depth(@NestedMultipart DataA a) {
            boolean hasFile = a.getB() != null
                    && a.getB().getC() != null
                    && a.getB().getC().getFile() != null;
            return ResponseEntity.ok(Map.of("hasFile", hasFile));
        }

        @PostMapping("/test-data-list")
        ResponseEntity<Map<String, Object>> submitDataItemList(@NestedMultipart DataItemListForm form) {
            int fileCount = 0;
            if (form.getItems() != null) {
                for (DataItem item : form.getItems()) {
                    if (item != null && item.getFile() != null) {
                        fileCount++;
                    }
                }
            }
            return ResponseEntity.ok(Map.of("fileCount", fileCount));
        }

        @PostMapping("/test-data-set")
        ResponseEntity<Map<String, Object>> submitDataSet(@NestedMultipart DataSetItemForm form) {
            int fileCount = 0;
            if (form.getItems() != null) {
                for (DataSetItem item : form.getItems()) {
                    if (item != null && item.getFile() != null) {
                        fileCount++;
                    }
                }
            }
            return ResponseEntity.ok(Map.of("fileCount", fileCount));
        }

        @PostMapping("/test-data-multifile-list")
        ResponseEntity<Map<String, Object>> submitDataMultiFileList(@NestedMultipart DataMultiFileForm form) {
            int fileCount = form.getImages() != null ? form.getImages().size() : 0;
            return ResponseEntity.ok(Map.of("fileCount", fileCount));
        }

        @PostMapping("/test-data-multifile-array")
        ResponseEntity<Map<String, Object>> submitDataMultiFileArray(@NestedMultipart DataMultiFileArrayForm form) {
            int fileCount = form.getFiles() != null ? form.getFiles().length : 0;
            return ResponseEntity.ok(Map.of("fileCount", fileCount));
        }

        @PostMapping("/test-data-map")
        ResponseEntity<Map<String, Object>> submitDataMap(@NestedMultipart DataMapForm form) {
            int fileCount = form.getDocuments() != null ? form.getDocuments().size() : 0;
            return ResponseEntity.ok(Map.of(
                    "title", form.getTitle() != null ? form.getTitle() : "",
                    "fileCount", fileCount
            ));
        }

        @PostMapping("/test-data-optional")
        ResponseEntity<Map<String, Object>> submitDataOptional(@NestedMultipart DataOptionalFileForm form) {
            return ResponseEntity.ok(Map.of(
                    "hasAvatar", form.getAvatar() != null && form.getAvatar().isPresent(),
                    "hasThumbnail", form.getThumbnail() != null && form.getThumbnail().isPresent()
            ));
        }

        @PostMapping("/test-data-json-merge")
        ResponseEntity<Map<String, Object>> submitDataJsonMerge(@NestedMultipart DataArticleForm form) {
            return ResponseEntity.ok(Map.of(
                    "title", form.getTitle() != null ? form.getTitle() : "",
                    "tags", form.getTags() != null ? form.getTags() : "",
                    "hasThumb", form.getThumb() != null
            ));
        }

        @PostMapping("/test-data-custom-prefix")
        ResponseEntity<Map<String, Object>> submitDataCustomPrefix(
                @NestedMultipart("data") DataPostForm form) {
            return ResponseEntity.ok(Map.of(
                    "title", form.getTitle() != null ? form.getTitle() : "",
                    "hasFile", form.getAttachment() != null && form.getAttachment().getFile() != null
            ));
        }

        @PostMapping("/test-data-with-requestparam")
        ResponseEntity<Map<String, Object>> submitDataWithRequestParam(
                @NestedMultipart DataPostForm form,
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
                @jakarta.validation.Valid @NestedMultipart ValidatedPostForm form) {
            return ResponseEntity.ok(Map.of("title", form.getTitle()));
        }

        @PostMapping("/test-validated-record")
        ResponseEntity<Map<String, Object>> submitValidatedRecord(
                @jakarta.validation.Valid @NestedMultipart ValidatedRecordPostForm form) {
            return ResponseEntity.ok(Map.of("title", form.title()));
        }

        @PostMapping("/test-unvalidated-bean")
        ResponseEntity<Map<String, Object>> submitUnvalidatedBean(
                @NestedMultipart ValidatedPostForm form) {
            return ResponseEntity.ok(Map.of("title", form.getTitle() != null ? form.getTitle() : ""));
        }

        @PostMapping("/test-validated-bean-nested")
        ResponseEntity<Map<String, Object>> submitValidatedBeanNested(
                @jakarta.validation.Valid @NestedMultipart ValidatedPostForm form) {
            return ResponseEntity.ok(Map.of(
                    "title", form.getTitle(),
                    "hasFile", form.getAttachment() != null && form.getAttachment().getFile() != null
            ));
        }

        @PostMapping("/test-validated-email")
        ResponseEntity<Map<String, Object>> submitValidatedEmail(
                @jakarta.validation.Valid @NestedMultipart ValidatedEmailForm form) {
            return ResponseEntity.ok(Map.of(
                    "email", form.getEmail(),
                    "age", form.getAge()
            ));
        }
    }

    // --- Tests ---

    @Test
    void shouldBindTwoDepthNestedDto() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "form.attachment.file", "test.txt", "text/plain", "hello".getBytes());

        mockMvc.perform(multipart("/test-2depth")
                        .file(file)
                        .param("form.title", "My Post"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("My Post"))
                .andExpect(jsonPath("$.hasFile").value(true));
    }

    @Test
    void shouldCoexistWithRequestParam() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "form.attachment.file", "test.txt", "text/plain", "hello".getBytes());

        mockMvc.perform(multipart("/test-with-requestparam")
                        .file(file)
                        .param("form.title", "My Post")
                        .param("tag", "important"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("My Post:important"))
                .andExpect(jsonPath("$.hasFile").value(true));
    }

    @Test
    void shouldBindListWithFilesAndTextFields() throws Exception {
        MockMultipartFile file0 = new MockMultipartFile(
                "form.items[0].file", "a.txt", "text/plain", "a".getBytes());
        MockMultipartFile file1 = new MockMultipartFile(
                "form.items[1].file", "b.txt", "text/plain", "b".getBytes());

        mockMvc.perform(multipart("/test-list")
                        .file(file0)
                        .file(file1)
                        .param("form.items[0].description", "First")
                        .param("form.items[1].description", "Second"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fileCount").value(2));
    }

    @Test
    void shouldBindThreeDepthNestedDto() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "a.b.c.file", "deep.txt", "text/plain", "deep".getBytes());

        mockMvc.perform(multipart("/test-3depth")
                        .file(file))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hasFile").value(true));
    }

    @Test
    void shouldBindListOfMultipartFileDirect() throws Exception {
        MockMultipartFile file0 = new MockMultipartFile(
                "form.images", "a.txt", "text/plain", "a".getBytes());
        MockMultipartFile file1 = new MockMultipartFile(
                "form.images", "b.txt", "text/plain", "b".getBytes());

        mockMvc.perform(multipart("/test-multifile-list")
                        .file(file0)
                        .file(file1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fileCount").value(2));
    }

    @Test
    void shouldBindMultipartFileArrayDirect() throws Exception {
        MockMultipartFile file0 = new MockMultipartFile(
                "form.files", "a.txt", "text/plain", "a".getBytes());
        MockMultipartFile file1 = new MockMultipartFile(
                "form.files", "b.txt", "text/plain", "b".getBytes());

        mockMvc.perform(multipart("/test-multifile-array")
                        .file(file0)
                        .file(file1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fileCount").value(2));
    }

    @Test
    void shouldBindSetWithFiles() throws Exception {
        MockMultipartFile file0 = new MockMultipartFile(
                "form.items[0].file", "a.txt", "text/plain", "a".getBytes());
        MockMultipartFile file1 = new MockMultipartFile(
                "form.items[1].file", "b.txt", "text/plain", "b".getBytes());

        mockMvc.perform(multipart("/test-set")
                        .file(file0)
                        .file(file1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fileCount").value(2));
    }

    @Test
    void shouldBindJsonPartFields() throws Exception {
        MockMultipartFile jsonPart = new MockMultipartFile(
                "form", "", "application/json",
                "{\"title\":\"Hello World\",\"tags\":\"java,spring\"}".getBytes());

        mockMvc.perform(multipart("/test-json-merge")
                        .file(jsonPart))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Hello World"))
                .andExpect(jsonPath("$.tags").value("java,spring"))
                .andExpect(jsonPath("$.hasThumb").value(false));
    }

    @Test
    void shouldMergeJsonPartWithFilePart() throws Exception {
        MockMultipartFile jsonPart = new MockMultipartFile(
                "form", "", "application/json",
                "{\"title\":\"Hello World\",\"tags\":\"java,spring\"}".getBytes());
        MockMultipartFile thumb = new MockMultipartFile(
                "form.thumb", "thumb.png", "image/png", "fake-image".getBytes());

        mockMvc.perform(multipart("/test-json-merge")
                        .file(jsonPart)
                        .file(thumb))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Hello World"))
                .andExpect(jsonPath("$.tags").value("java,spring"))
                .andExpect(jsonPath("$.hasThumb").value(true));
    }

    @Test
    void shouldBindMapWithMultipleKeysAndTextField() throws Exception {
        MockMultipartFile file0 = new MockMultipartFile(
                "form.documents[contract]", "contract.pdf",
                "application/pdf", "c".getBytes());
        MockMultipartFile file1 = new MockMultipartFile(
                "form.documents[id]", "id.jpg",
                "image/jpeg", "i".getBytes());

        mockMvc.perform(multipart("/test-map")
                        .file(file0)
                        .file(file1)
                        .param("form.title", "My Form"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("My Form"))
                .andExpect(jsonPath("$.fileCount").value(2));
    }

    @Test
    void shouldBindMapOfStringToStringViaParameterBinding() throws Exception {
        mockMvc.perform(multipart("/test-map-text")
                        .param("form.metadata[key1]", "value1")
                        .param("form.metadata[key2]", "value2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.size").value(2));
    }

    @Test
    void shouldThrowConflictWhenFieldInBothJsonAndTextParam() {
        MockMultipartFile jsonPart = new MockMultipartFile(
                "form", "", "application/json",
                "{\"title\":\"From JSON\"}".getBytes());

        assertThrows(ServletException.class, () -> {
            mockMvc.perform(multipart("/test-json-merge")
                    .file(jsonPart)
                    .param("form.title", "From text"));
        });
    }

    // --- New tests ---

    @Test
    void shouldBindOptionalWithFilePresent() throws Exception {
        MockMultipartFile avatar = new MockMultipartFile(
                "form.avatar", "avatar.png", "image/png", "a".getBytes());

        mockMvc.perform(multipart("/test-optional")
                        .file(avatar))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hasAvatar").value(true))
                .andExpect(jsonPath("$.hasThumbnail").value(false));
    }

    @Test
    void shouldBindOptionalBothPresentAndAbsent() throws Exception {
        MockMultipartFile avatar = new MockMultipartFile(
                "form.avatar", "avatar.png", "image/png", "a".getBytes());
        MockMultipartFile thumb = new MockMultipartFile(
                "form.thumbnail", "thumb.png", "image/png", "t".getBytes());

        mockMvc.perform(multipart("/test-optional")
                        .file(avatar)
                        .file(thumb))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hasAvatar").value(true))
                .andExpect(jsonPath("$.hasThumbnail").value(true));
    }

    @Test
    void shouldBindNestedListWithinList() throws Exception {
        MockMultipartFile file00 = new MockMultipartFile(
                "form.items[0].subItems[0].file", "a.txt", "text/plain", "a".getBytes());
        MockMultipartFile file01 = new MockMultipartFile(
                "form.items[0].subItems[1].file", "b.txt", "text/plain", "b".getBytes());
        MockMultipartFile file10 = new MockMultipartFile(
                "form.items[1].subItems[0].file", "c.txt", "text/plain", "c".getBytes());

        mockMvc.perform(multipart("/test-nested-list")
                        .file(file00)
                        .file(file01)
                        .file(file10))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fileCount").value(3));
    }

    @Test
    void shouldHandleDiscontinuousListIndices() throws Exception {
        MockMultipartFile file0 = new MockMultipartFile(
                "form.items[0].file", "a.txt", "text/plain", "a".getBytes());
        MockMultipartFile file2 = new MockMultipartFile(
                "form.items[2].file", "c.txt", "text/plain", "c".getBytes());

        mockMvc.perform(multipart("/test-list")
                        .file(file0)
                        .file(file2)
                        .param("form.items[0].description", "First")
                        .param("form.items[2].description", "Third"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fileCount").value(2));
    }

    @Test
    void shouldBindArrayOfNestedDtos() throws Exception {
        MockMultipartFile file0 = new MockMultipartFile(
                "form.attachments[0].file", "a.txt", "text/plain", "a".getBytes());
        MockMultipartFile file1 = new MockMultipartFile(
                "form.attachments[1].file", "b.txt", "text/plain", "b".getBytes());

        mockMvc.perform(multipart("/test-array-dto")
                        .file(file0)
                        .file(file1)
                        .param("form.attachments[0].name", "Doc A")
                        .param("form.attachments[1].name", "Doc B"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fileCount").value(2));
    }

    @Test
    void shouldBindWithCustomAnnotationPrefix() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "data.attachment.file", "test.txt", "text/plain", "hello".getBytes());

        mockMvc.perform(multipart("/test-custom-prefix")
                        .file(file)
                        .param("data.title", "Custom"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Custom"))
                .andExpect(jsonPath("$.hasFile").value(true));
    }

    @Test
    void shouldHandleNoMatchingFilesGracefully() throws Exception {
        mockMvc.perform(multipart("/test-2depth")
                        .param("form.title", "No File"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("No File"))
                .andExpect(jsonPath("$.hasFile").value(false));
    }

    @Test
    void shouldBindMultipleNestedDtoFields() throws Exception {
        MockMultipartFile file1 = new MockMultipartFile(
                "form.a.b.c.file", "deep.txt", "text/plain", "deep".getBytes());
        MockMultipartFile file2 = new MockMultipartFile(
                "form.attachment.file", "attach.txt", "text/plain", "attach".getBytes());

        mockMvc.perform(multipart("/test-multi-nested")
                        .file(file1)
                        .file(file2))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fileCount").value(2));
    }

    // --- Record tests ---

    @Test
    void shouldBindFlatRecordWithTextAndFile() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "form.attachment.file", "test.txt", "text/plain", "hello".getBytes());

        mockMvc.perform(multipart("/test-record-flat")
                        .file(file)
                        .param("form.title", "My Post"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("My Post"))
                .andExpect(jsonPath("$.hasFile").value(true));
    }

    @Test
    void shouldBindTwoDepthNestedRecord() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "form.attachment.file", "test.txt", "text/plain", "hello".getBytes());

        mockMvc.perform(multipart("/test-record-2depth")
                        .file(file)
                        .param("form.title", "Record Title")
                        .param("form.attachment.description", "My Desc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Record Title"))
                .andExpect(jsonPath("$.description").value("My Desc"))
                .andExpect(jsonPath("$.hasFile").value(true));
    }

    @Test
    void shouldBindThreeDepthNestedRecord() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "a.b.c.file", "deep.txt", "text/plain", "deep".getBytes());

        mockMvc.perform(multipart("/test-record-3depth")
                        .file(file))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hasFile").value(true));
    }

    @Test
    void shouldBindRecordWithListOfRecords() throws Exception {
        MockMultipartFile file0 = new MockMultipartFile(
                "form.items[0].file", "a.txt", "text/plain", "a".getBytes());
        MockMultipartFile file1 = new MockMultipartFile(
                "form.items[1].file", "b.txt", "text/plain", "b".getBytes());

        mockMvc.perform(multipart("/test-record-list")
                        .file(file0)
                        .file(file1)
                        .param("form.items[0].description", "First")
                        .param("form.items[1].description", "Second"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fileCount").value(2));
    }

    @Test
    void shouldBindRecordWithSetOfRecords() throws Exception {
        MockMultipartFile file0 = new MockMultipartFile(
                "form.items[0].file", "a.txt", "text/plain", "a".getBytes());
        MockMultipartFile file1 = new MockMultipartFile(
                "form.items[1].file", "b.txt", "text/plain", "b".getBytes());

        mockMvc.perform(multipart("/test-record-set")
                        .file(file0)
                        .file(file1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fileCount").value(2));
    }

    @Test
    void shouldBindRecordWithListOfMultipartFile() throws Exception {
        MockMultipartFile file0 = new MockMultipartFile(
                "form.images", "a.txt", "text/plain", "a".getBytes());
        MockMultipartFile file1 = new MockMultipartFile(
                "form.images", "b.txt", "text/plain", "b".getBytes());

        mockMvc.perform(multipart("/test-record-multifile-list")
                        .file(file0)
                        .file(file1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fileCount").value(2));
    }

    @Test
    void shouldBindRecordWithMultipartFileArray() throws Exception {
        MockMultipartFile file0 = new MockMultipartFile(
                "form.files", "a.txt", "text/plain", "a".getBytes());
        MockMultipartFile file1 = new MockMultipartFile(
                "form.files", "b.txt", "text/plain", "b".getBytes());

        mockMvc.perform(multipart("/test-record-multifile-array")
                        .file(file0)
                        .file(file1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fileCount").value(2));
    }

    @Test
    void shouldBindRecordWithMapOfMultipartFile() throws Exception {
        MockMultipartFile file0 = new MockMultipartFile(
                "form.documents[contract]", "contract.pdf",
                "application/pdf", "c".getBytes());
        MockMultipartFile file1 = new MockMultipartFile(
                "form.documents[id]", "id.jpg",
                "image/jpeg", "i".getBytes());

        mockMvc.perform(multipart("/test-record-map")
                        .file(file0)
                        .file(file1)
                        .param("form.title", "Record Map"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Record Map"))
                .andExpect(jsonPath("$.fileCount").value(2));
    }

    @Test
    void shouldBindRecordWithOptionalPresentAndAbsent() throws Exception {
        MockMultipartFile avatar = new MockMultipartFile(
                "form.avatar", "avatar.png", "image/png", "a".getBytes());

        mockMvc.perform(multipart("/test-record-optional")
                        .file(avatar))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hasAvatar").value(true))
                .andExpect(jsonPath("$.hasThumbnail").value(false));
    }

    @Test
    void shouldBindRecordWithJsonMerge() throws Exception {
        MockMultipartFile jsonPart = new MockMultipartFile(
                "form", "", "application/json",
                "{\"title\":\"Hello Record\",\"tags\":\"java,record\"}".getBytes());

        mockMvc.perform(multipart("/test-record-json-merge")
                        .file(jsonPart))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Hello Record"))
                .andExpect(jsonPath("$.tags").value("java,record"))
                .andExpect(jsonPath("$.hasThumb").value(false));
    }

    @Test
    void shouldBindRecordWithJsonMergeAndFilePart() throws Exception {
        MockMultipartFile jsonPart = new MockMultipartFile(
                "form", "", "application/json",
                "{\"title\":\"Hello Record\",\"tags\":\"java,record\"}".getBytes());
        MockMultipartFile thumb = new MockMultipartFile(
                "form.thumb", "thumb.png", "image/png", "fake-image".getBytes());

        mockMvc.perform(multipart("/test-record-json-merge")
                        .file(jsonPart)
                        .file(thumb))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Hello Record"))
                .andExpect(jsonPath("$.tags").value("java,record"))
                .andExpect(jsonPath("$.hasThumb").value(true));
    }

    @Test
    void shouldBindRecordWithCustomPrefix() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "data.attachment.file", "test.txt", "text/plain", "hello".getBytes());

        mockMvc.perform(multipart("/test-record-custom-prefix")
                        .file(file)
                        .param("data.title", "Custom"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Custom"))
                .andExpect(jsonPath("$.hasFile").value(true));
    }

    @Test
    void shouldCoexistRecordWithRequestParam() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "form.attachment.file", "test.txt", "text/plain", "hello".getBytes());

        mockMvc.perform(multipart("/test-record-with-requestparam")
                        .file(file)
                        .param("form.title", "My Post")
                        .param("tag", "important"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("My Post:important"))
                .andExpect(jsonPath("$.hasFile").value(true));
    }

    @Test
    void shouldHandleNoMatchingFilesForRecord() throws Exception {
        mockMvc.perform(multipart("/test-record-flat")
                        .param("form.title", "No File"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("No File"))
                .andExpect(jsonPath("$.hasFile").value(false));
    }

    // --- Kotlin data class tests ---

    @Test
    void shouldBindDataClassFlat() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "form.attachment.file", "test.txt", "text/plain", "hello".getBytes());

        mockMvc.perform(multipart("/test-data-flat")
                        .file(file)
                        .param("form.title", "Data Post"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Data Post"))
                .andExpect(jsonPath("$.hasFile").value(true));
    }

    @Test
    void shouldBindDataClass2Depth() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "form.attachment.file", "test.txt", "text/plain", "hello".getBytes());

        mockMvc.perform(multipart("/test-data-2depth")
                        .file(file)
                        .param("form.title", "Data Post")
                        .param("form.attachment.description", "A file description"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Data Post"))
                .andExpect(jsonPath("$.description").value("A file description"))
                .andExpect(jsonPath("$.hasFile").value(true));
    }

    @Test
    void shouldBindDataClass3Depth() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "a.b.c.file", "deep.txt", "text/plain", "deep".getBytes());

        mockMvc.perform(multipart("/test-data-3depth")
                        .file(file))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hasFile").value(true));
    }

    @Test
    void shouldBindDataClassListOfRecords() throws Exception {
        MockMultipartFile file0 = new MockMultipartFile(
                "form.items[0].file", "a.txt", "text/plain", "a".getBytes());
        MockMultipartFile file1 = new MockMultipartFile(
                "form.items[1].file", "b.txt", "text/plain", "b".getBytes());

        mockMvc.perform(multipart("/test-data-list")
                        .file(file0)
                        .file(file1)
                        .param("form.items[0].description", "First")
                        .param("form.items[1].description", "Second"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fileCount").value(2));
    }

    @Test
    void shouldBindDataClassSetOfRecords() throws Exception {
        MockMultipartFile file0 = new MockMultipartFile(
                "form.items[0].file", "a.txt", "text/plain", "a".getBytes());
        MockMultipartFile file1 = new MockMultipartFile(
                "form.items[1].file", "b.txt", "text/plain", "b".getBytes());

        mockMvc.perform(multipart("/test-data-set")
                        .file(file0)
                        .file(file1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fileCount").value(2));
    }

    @Test
    void shouldBindDataClassListOfMultipartFile() throws Exception {
        MockMultipartFile file0 = new MockMultipartFile(
                "form.images", "a.txt", "text/plain", "a".getBytes());
        MockMultipartFile file1 = new MockMultipartFile(
                "form.images", "b.txt", "text/plain", "b".getBytes());

        mockMvc.perform(multipart("/test-data-multifile-list")
                        .file(file0)
                        .file(file1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fileCount").value(2));
    }

    @Test
    void shouldBindDataClassMultipartFileArray() throws Exception {
        MockMultipartFile file0 = new MockMultipartFile(
                "form.files", "a.txt", "text/plain", "a".getBytes());
        MockMultipartFile file1 = new MockMultipartFile(
                "form.files", "b.txt", "text/plain", "b".getBytes());

        mockMvc.perform(multipart("/test-data-multifile-array")
                        .file(file0)
                        .file(file1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fileCount").value(2));
    }

    @Test
    void shouldBindDataClassMapOfMultipartFile() throws Exception {
        MockMultipartFile file0 = new MockMultipartFile(
                "form.documents[contract]", "contract.pdf",
                "application/pdf", "c".getBytes());
        MockMultipartFile file1 = new MockMultipartFile(
                "form.documents[id]", "id.jpg",
                "image/jpeg", "i".getBytes());

        mockMvc.perform(multipart("/test-data-map")
                        .file(file0)
                        .file(file1)
                        .param("form.title", "Data Map"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Data Map"))
                .andExpect(jsonPath("$.fileCount").value(2));
    }

    @Test
    void shouldBindDataClassOptionalPresentAndAbsent() throws Exception {
        MockMultipartFile avatar = new MockMultipartFile(
                "form.avatar", "avatar.png", "image/png", "a".getBytes());

        mockMvc.perform(multipart("/test-data-optional")
                        .file(avatar))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hasAvatar").value(true))
                .andExpect(jsonPath("$.hasThumbnail").value(false));
    }

    @Test
    void shouldBindDataClassJsonMerge() throws Exception {
        MockMultipartFile jsonPart = new MockMultipartFile(
                "form", "", "application/json",
                "{\"title\":\"Hello Data\",\"tags\":\"kotlin,data\"}".getBytes());

        mockMvc.perform(multipart("/test-data-json-merge")
                        .file(jsonPart))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Hello Data"))
                .andExpect(jsonPath("$.tags").value("kotlin,data"))
                .andExpect(jsonPath("$.hasThumb").value(false));
    }

    @Test
    void shouldBindDataClassJsonMergeAndFilePart() throws Exception {
        MockMultipartFile jsonPart = new MockMultipartFile(
                "form", "", "application/json",
                "{\"title\":\"Hello Data\",\"tags\":\"kotlin,data\"}".getBytes());
        MockMultipartFile thumb = new MockMultipartFile(
                "form.thumb", "thumb.png", "image/png", "fake-image".getBytes());

        mockMvc.perform(multipart("/test-data-json-merge")
                        .file(jsonPart)
                        .file(thumb))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Hello Data"))
                .andExpect(jsonPath("$.tags").value("kotlin,data"))
                .andExpect(jsonPath("$.hasThumb").value(true));
    }

    @Test
    void shouldBindDataClassWithCustomPrefix() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "data.attachment.file", "test.txt", "text/plain", "hello".getBytes());

        mockMvc.perform(multipart("/test-data-custom-prefix")
                        .file(file)
                        .param("data.title", "Custom"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Custom"))
                .andExpect(jsonPath("$.hasFile").value(true));
    }

    @Test
    void shouldCoexistDataClassWithRequestParam() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "form.attachment.file", "test.txt", "text/plain", "hello".getBytes());

        mockMvc.perform(multipart("/test-data-with-requestparam")
                        .file(file)
                        .param("form.title", "My Post")
                        .param("tag", "important"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("My Post:important"))
                .andExpect(jsonPath("$.hasFile").value(true));
    }

    @Test
    void shouldHandleNoMatchingFilesForDataClass() throws Exception {
        mockMvc.perform(multipart("/test-data-flat")
                        .param("form.title", "No File"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("No File"))
                .andExpect(jsonPath("$.hasFile").value(false));
    }

    // --- Validation tests ---

    @Test
    void shouldReturn400WhenValidatedBeanTitleIsBlank() throws Exception {
        mockMvc.perform(multipart("/test-validated-bean")
                        .param("form.title", ""))
                .andExpect(status().isBadRequest());
    }

    @Test
    void shouldReturn400WhenValidatedBeanMissingFile() throws Exception {
        // ValidatedAttachment is created by the file injector, so @NotNull on file fails
        mockMvc.perform(multipart("/test-validated-bean")
                        .param("form.title", "Valid Title"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void shouldReturn400WhenValidatedRecordTitleIsBlank() throws Exception {
        mockMvc.perform(multipart("/test-validated-record")
                        .param("form.title", ""))
                .andExpect(status().isBadRequest());
    }

    @Test
    void shouldReturn200WhenValidatedRecordIsValid() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "form.attachment.file", "test.txt", "text/plain", "hello".getBytes());

        mockMvc.perform(multipart("/test-validated-record")
                        .file(file)
                        .param("form.title", "Valid Record")
                        .param("form.attachment.description", "A valid description"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Valid Record"));
    }

    @Test
    void shouldReturn200WhenNoValidAnnotationEvenIfInvalid() throws Exception {
        mockMvc.perform(multipart("/test-unvalidated-bean")
                        .param("form.title", ""))
                .andExpect(status().isOk());
    }

    @Test
    void shouldReturn400WhenNestedValidatedAttachmentHasNullFile() throws Exception {
        // ValidatedAttachment is created by the file injector, so @NotNull on file fails
        mockMvc.perform(multipart("/test-validated-bean-nested")
                        .param("form.title", "Test"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void shouldReturn200WhenNestedValidatedIsValid() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "form.attachment.file", "test.txt", "text/plain", "hello".getBytes());

        mockMvc.perform(multipart("/test-validated-bean-nested")
                        .file(file)
                        .param("form.title", "Test")
                        .param("form.attachment.description", "A valid description"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Test"))
                .andExpect(jsonPath("$.hasFile").value(true));
    }

    @Test
    void shouldReturn400WhenEmailAndAgeInvalid() throws Exception {
        mockMvc.perform(multipart("/test-validated-email")
                        .param("form.email", "not-an-email")
                        .param("form.age", "15"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void shouldReturn200WhenEmailAndAgeValid() throws Exception {
        mockMvc.perform(multipart("/test-validated-email")
                        .param("form.email", "user@example.com")
                        .param("form.age", "25"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("user@example.com"))
                .andExpect(jsonPath("$.age").value(25));
    }

    @Test
    void shouldReturn400WhenNestedDescriptionTooLong() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "form.attachment.file", "test.txt", "text/plain", "hello".getBytes());
        String longDesc = "a".repeat(101);

        mockMvc.perform(multipart("/test-validated-bean-nested")
                        .file(file)
                        .param("form.title", "Test")
                        .param("form.attachment.description", longDesc))
                .andExpect(status().isBadRequest());
    }
}
