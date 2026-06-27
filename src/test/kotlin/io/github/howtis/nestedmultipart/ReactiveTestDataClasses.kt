package io.github.howtis.nestedmultipart

import org.springframework.http.codec.multipart.FilePart
import java.util.Optional

// Flat data class
data class ReactiveDataAttachment(
    val file: FilePart?,
    val description: String?
)

// 2-depth nested
data class ReactiveDataPostForm(
    val title: String?,
    val attachment: ReactiveDataAttachment?
)

// 3-depth nested
data class ReactiveDataC(val file: FilePart?)
data class ReactiveDataB(val c: ReactiveDataC?)
data class ReactiveDataA(val b: ReactiveDataB?)

// List of data class
data class ReactiveDataItem(
    val file: FilePart?,
    val description: String?
)
data class ReactiveDataItemListForm(val items: List<ReactiveDataItem>?)

// Set of data class
data class ReactiveDataSetItem(val file: FilePart?)
data class ReactiveDataSetItemForm(val items: Set<ReactiveDataSetItem>?)

// Multi-file list/array
data class ReactiveDataMultiFileForm(val images: List<FilePart>?)
data class ReactiveDataMultiFileArrayForm(val files: Array<FilePart>?)

// Map of file
data class ReactiveDataMapForm(
    val documents: Map<String, FilePart>?,
    val title: String?
)

// Optional file
data class ReactiveDataOptionalFileForm(
    val avatar: Optional<FilePart>?,
    val thumbnail: Optional<FilePart>?
)

// JSON merge
data class ReactiveDataArticleForm(
    val title: String?,
    val tags: String?,
    val thumb: FilePart?
)
