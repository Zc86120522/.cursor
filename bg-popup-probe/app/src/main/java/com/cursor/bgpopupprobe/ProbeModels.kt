package com.cursor.bgpopupprobe

enum class ProbeStatus {
    GRANTED,
    DENIED,
    UNKNOWN,
    NA
}

data class ProbeItem(
    val id: String,
    val title: String,
    val grade: String,
    val status: ProbeStatus,
    val detail: String,
    val actionLabel: String? = null,
    val action: (() -> Unit)? = null
)
