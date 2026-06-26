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
    void shouldBindMapOfStringToStringViaPass1() throws Exception {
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
}
