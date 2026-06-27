package io.github.howtis.nestedmultipart

import org.springframework.web.multipart.MultipartFile
import java.util.Optional

// Flat data class
data class DataAttachment(
    val file: MultipartFile?,
    val description: String?
)

// 2-depth nested
data class DataPostForm(
    val title: String?,
    val attachment: DataAttachment?
)

// 3-depth nested
data class DataC(val file: MultipartFile?)
data class DataB(val c: DataC?)
data class DataA(val b: DataB?)

// List of data class
data class DataItem(
    val file: MultipartFile?,
    val description: String?
)
data class DataItemListForm(val items: List<DataItem>?)

// Set of data class
data class DataSetItem(val file: MultipartFile?)
data class DataSetItemForm(val items: Set<DataSetItem>?)

// Multi-file list/array
data class DataMultiFileForm(val images: List<MultipartFile>?)
data class DataMultiFileArrayForm(val files: Array<MultipartFile>?)

// Map of file
data class DataMapForm(
    val documents: Map<String, MultipartFile>?,
    val title: String?
)

// Optional file
data class DataOptionalFileForm(
    val avatar: Optional<MultipartFile>?,
    val thumbnail: Optional<MultipartFile>?
)

// JSON merge
data class DataArticleForm(
    val title: String?,
    val tags: String?,
    val thumb: MultipartFile?
)
