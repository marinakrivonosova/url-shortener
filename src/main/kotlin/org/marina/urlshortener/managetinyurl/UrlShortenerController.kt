package org.marina.urlshortener.managetinyurl

import jakarta.validation.Valid
import org.apache.commons.validator.routines.UrlValidator
import org.marina.urlshortener.errors.InvalidUrlError
import org.marina.urlshortener.managetinyurl.dto.CreateShortUrlRequest
import org.marina.urlshortener.managetinyurl.dto.CreateShortUrlResponse
import org.marina.urlshortener.util.getLogger
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RestController
import java.net.URI

@RestController
class UrlShortenerController(private val urlShortenerService: UrlShortenerService) {

    private val logger = getLogger(UrlShortenerController::class.java)

    @PostMapping(
        "/short-url",
        consumes = [MediaType.APPLICATION_JSON_VALUE],
        produces = [MediaType.APPLICATION_JSON_VALUE],
    )
    fun createShortUrl(@RequestBody @Valid request: CreateShortUrlRequest): ResponseEntity<CreateShortUrlResponse> {
        val url = request.url.trim()
        if (!URL_VALIDATOR.isValid(url)) {
            logger.info("Rejected invalid URL input")
            throw InvalidUrlError("Invalid URL: $url")
        }
        val shortUrl = urlShortenerService.createShortUrl(url)
        return ResponseEntity.status(HttpStatus.CREATED).body(CreateShortUrlResponse(shortUrl))
    }

    @GetMapping("/{url}")
    fun resolveTinyUrl(@PathVariable url: String): ResponseEntity<Void> {
        val longUrl = urlShortenerService.resolveShortUrl(url)
        return ResponseEntity.status(HttpStatus.FOUND)
            .location(URI.create(longUrl))
            .build()
    }

    companion object {
        private val URL_VALIDATOR = UrlValidator(arrayOf("http", "https"))
    }
}
