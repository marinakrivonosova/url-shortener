package org.marina.urlshortener.managetinyurl.dto

import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size

const val MAX_URL_LENGTH = 2048

data class CreateShortUrlRequest(
    @field:NotBlank
    @field:Size(max = MAX_URL_LENGTH)
    val url: String,
)
