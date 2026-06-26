# Nested Multipart Spring Boot Starter

중첩된 `multipart/form-data` 요청을 복잡한 DTO 구조에 자동으로 바인딩해주는 Spring Boot 스타터입니다. 더 이상 `HttpServletRequest`를 수동으로 파싱할 필요 없이, 컨트롤러 파라미터에 `@NestedMultipart`만 붙이면 됩니다.

## 기능

- **깊게 중첩된 DTO** — 어떤 깊이든 파일 바인딩 (`a.b.c.file`)
- **컬렉션** — `List`, `Set`, 그리고 DTO 배열, 각각 파일 포함 가능
- **Map** — `Map<String, MultipartFile>`으로 동적 파일 필드 지원
- **직접 파일 리스트** — `List<MultipartFile>` 및 `MultipartFile[]`
- **`Optional<MultipartFile>`** — 있을 수도 있고 없을 수도 있는 파일
- **JSON 파트 병합** — 같은 요청에서 JSON 바디와 파일 파트를 결합
- **커스텀 프리픽스** — `@NestedMultipart("data")`로 파라미터 이름 프리픽스 변경
- **`@RequestParam`과 공존** — 혼합된 파라미터를 자연스럽게 처리
- **설정 불필요** — Spring Boot 자동 구성으로 자동 등록

## 요구 사항

- Java 17+
- Spring Boot 3.2+
- Spring Web MVC (WebFlux 미지원)

## 설치

### Gradle

```groovy
repositories {
    mavenCentral()
}

dependencies {
    implementation 'io.github.howtis:nested-multipart-spring-boot-starter:1.0.0'
}
```

### Maven

```xml
<dependency>
    <groupId>io.github.howtis</groupId>
    <artifactId>nested-multipart-spring-boot-starter</artifactId>
    <version>1.0.0</version>
</dependency>
```

## 사용법

### 기본 중첩 DTO

```java
// DTO
public class Attachment {
    private MultipartFile file;
    private String description;
    // getter와 setter
}

public class PostForm {
    private String title;
    private Attachment attachment;
    // getter와 setter
}

// 컨트롤러
@PostMapping("/posts")
public ResponseEntity<?> create(@NestedMultipart PostForm form) {
    // form.getTitle()        -> "My Post"
    // form.getAttachment().getFile()      -> 업로드된 파일
    // form.getAttachment().getDescription() -> "My description"
}
```

다음과 같이 multipart 파트로 요청을 보냅니다:
```
form.title: My Post
form.attachment.description: My description
form.attachment.file: [바이너리 데이터]
```

### 3단계 깊이 중첩

DTO는 임의의 깊이로 중첩될 수 있습니다. 파일 파트는 점 표기법으로 DTO 구조와 매칭됩니다:

```java
public class C {
    private MultipartFile file;
}
public class B {
    private C c;
}
public class A {
    private B b;
}

@PostMapping("/deep")
public ResponseEntity<?> deep(@NestedMultipart A a) {
    // a.getB().getC().getFile() -> 업로드된 파일
}
```

요청 파트 이름: `a.b.c.file`

### DTO 리스트

```java
public class Item {
    private MultipartFile file;
    private String description;
}
public class ItemListForm {
    private List<Item> items;
}

@PostMapping("/items")
public ResponseEntity<?> createItems(@NestedMultipart ItemListForm form) {
    // form.getItems().get(0).getFile() -> 첫 번째 파일
    // form.getItems().get(1).getFile() -> 두 번째 파일
}
```

요청 파트:
```
form.items[0].description: First item
form.items[0].file: [바이너리 데이터]
form.items[1].description: Second item
form.items[1].file: [바이너리 데이터]
```

불연속 인덱스(예: `[0]`과 `[2]`)도 지원되며, 누락된 인덱스는 `null`로 채워집니다.

### DTO Set

`List<Item>`과 동일하지만 `java.util.Set<Item>`을 사용합니다:

```java
public class SetItemForm {
    private Set<SetItem> items;
}
```

### DTO 배열

```java
public class ArrayAttachmentForm {
    private Attachment[] attachments;
}

@PostMapping("/attachments")
public ResponseEntity<?> createAttachments(@NestedMultipart ArrayAttachmentForm form) {
    // form.getAttachments()[0].getFile() -> 첫 번째 파일
}
```

### MultipartFile 직접 리스트

필드가 `List<MultipartFile>` 또는 `MultipartFile[]`인 경우, 중첩 DTO 래퍼 없이 파일이 직접 주입됩니다:

```java
public class MultiFileForm {
    private List<MultipartFile> images;
}

@PostMapping("/images")
public ResponseEntity<?> uploadImages(@NestedMultipart MultiFileForm form) {
    // form.getImages().get(0) -> 첫 번째 이미지
    // form.getImages().get(1) -> 두 번째 이미지
}
```

같은 파트 이름으로 여러 파일을 전송합니다:
```
form.images: [바이너리 데이터 1]
form.images: [바이너리 데이터 2]
```

### Map<String, MultipartFile>

```java
public class MapForm {
    private Map<String, MultipartFile> documents;
    private String title;
}

@PostMapping("/documents")
public ResponseEntity<?> uploadDocuments(@NestedMultipart MapForm form) {
    // form.getDocuments().get("contract") -> 계약서 파일
    // form.getDocuments().get("id")       -> 신분증 파일
}
```

요청 파트:
```
form.title: Documents
form.documents[contract]: [바이너리 데이터]
form.documents[id]: [바이너리 데이터]
```

### Optional&lt;MultipartFile&gt;

```java
public class OptionalFileForm {
    private Optional<MultipartFile> avatar;
    private Optional<MultipartFile> thumbnail;
}

@PostMapping("/profile")
public ResponseEntity<?> uploadProfile(@NestedMultipart OptionalFileForm form) {
    // form.getAvatar().isPresent()    -> avatar가 전송되었으면 true
    // form.getThumbnail().isPresent() -> thumbnail이 전송되었으면 true
}
```

파일이 누락되면 `Optional.empty()`가 됩니다.

### JSON 파트 병합

구조화된 데이터를 JSON 파트로 파일 파트와 함께 전송합니다. JSON 필드는 Jackson의 `readerForUpdating`을 사용하여 DTO에 병합됩니다:

```java
public class ArticleForm {
    private String title;
    private String tags;
    private MultipartFile thumb;
}

@PostMapping("/article")
public ResponseEntity<?> createArticle(@NestedMultipart ArticleForm form) {
    // form.getTitle() -> "Hello World"
    // form.getTags()  -> "java,spring"
    // form.getThumb() -> 업로드된 썸네일
}
```

요청 파트:
```
form: {"title":"Hello World","tags":"java,spring"}  (Content-Type: application/json)
form.thumb: [바이너리 데이터]
```

> 동일한 필드가 JSON 파트와 텍스트 파라미터 양쪽에 나타나면 충돌 오류가 발생합니다.

### 커스텀 프리픽스

어노테이션 값으로 파라미터 이름 프리픽스를 변경할 수 있습니다:

```java
@PostMapping("/submit")
public ResponseEntity<?> submit(@NestedMultipart("data") PostForm form) {
    // 파트는 "data." 프리픽스 아래에 있어야 합니다
    // data.title, data.attachment.file, ...
}
```

### @RequestParam과 함께 사용

`@NestedMultipart`는 표준 `@RequestParam`과 함께 사용할 수 있습니다:

```java
@PostMapping("/submit")
public ResponseEntity<?> submit(
        @NestedMultipart PostForm form,
        @RequestParam("tag") String tag) {
    // form과 tag 모두 올바르게 바인딩됩니다
}
```

## 동작 방식

바인딩은 세 단계로 이루어집니다:

```mermaid
flowchart TD
    A[multipart/form-data 요청] --> B[1단계: DataBinder]
    B --> C[1.5단계: JSON 병합]
    C --> D[2단계: 파일 주입]
    B -->|텍스트 필드 바인딩| E["form.title, form.items[0].description"]
    C -->|JSON 바디 병합| F["form: {'title':'...','tags':'...'}"]
    D -->|MultipartFile 주입| G[form.attachment.file, form.images]
```

1. **1단계** — `ServletRequestDataBinder`가 텍스트/기본형 필드를 바인딩합니다 (파라미터 이름 프리픽스 제거)
2. **1.5단계** — JSON 파트(`Content-Type: application/json`)를 역직렬화하여 Jackson으로 병합합니다. 1단계 필드와 충돌 시 거부됩니다.
3. **2단계** — `MultipartFileFieldInjector`가 리플렉션을 통해 DTO 트리를 재귀적으로 순회하며, 점 경로로 파일 파트를 매칭하고 `MultipartFile` 인스턴스를 주입합니다

## DTO 요구 사항

- DTO에는 **기본 생성자**가 있어야 합니다
- 필드에는 JavaBeans 규칙을 따르는 **getter와 setter**가 있어야 합니다
- 어노테이션에 프리픽스를 지정하지 않으려면 `-parameters` 컴파일러 플래그를 추가하세요 (Gradle: 자동 설정됨; Maven: `maven-compiler-plugin`에 `<parameters>true</parameters>` 설정)

## 설정

설정이 필요하지 않습니다. 스타터는 Spring Boot의 `AutoConfiguration.imports` 메커니즘을 통해 자동 등록됩니다.

```properties
# 비활성화하려면 (일반적이지 않음):
spring.autoconfigure.exclude=io.github.howtis.nestedmultipart.NestedMultipartAutoConfiguration
```

## 제한 사항

- Spring Web MVC (Servlet 기반)에서만 작동하며, WebFlux는 지원하지 않습니다
- DTO에는 기본 생성자가 있어야 합니다
- `MultipartFile`이 아닌 값을 갖는 `Map` 필드(예: `Map<String, String>`)는 1단계에서만 바인딩되며 표준 Spring 바인딩 표기법을 사용합니다
