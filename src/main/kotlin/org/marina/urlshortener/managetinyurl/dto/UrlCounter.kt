package org.marina.urlshortener.managetinyurl.dto

import org.springframework.data.annotation.Id
import org.springframework.data.mongodb.core.mapping.Document

@Document(collection = "counters")
data class UrlCounter(@Id val id: String, val seq: Long = 0)
