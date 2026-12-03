package org.marina.urlshortener.managetinyurl

import org.marina.urlshortener.errors.PathResolveError
import org.marina.urlshortener.managetinyurl.dto.ShortUrl
import org.marina.urlshortener.util.UrlShortenerUtil
import org.marina.urlshortener.util.getLogger
import org.springframework.beans.factory.annotation.Value
import org.springframework.dao.DuplicateKeyException
import org.springframework.stereotype.Service

@Service
class UrlShortenerService(
    private val urlRepository: UrlShortenerRepository,
    private val sequence: ShortUrlSequence,
    @Value("\${spring.application.url}") private val urlHead: String,
) {

    private val logger = getLogger(UrlShortenerService::class.java)

    private val util = UrlShortenerUtil()

    fun createShortUrl(longUrl: String): String {
        val id = saveWithFreeId(longUrl)
        logger.info("Created short url id {}", id)
        return urlHead + id
    }

    fun resolveShortUrl(id: String): String {
        logger.debug("Resolving short url id {}", id)
        return urlRepository
            .findById(id)
            .orElseThrow { PathResolveError("Path cannot be resolved") }
            .longUrl
    }

    /**
     * Inserts (never overwrites) the mapping under the next free id.
     * The insert is the actual guard: if the id is already taken (for example by data written
     * before the counter existed), the duplicate key error is caught and the next value is used.
     */
    private fun saveWithFreeId(longUrl: String): String {
        repeat(MAX_ID_ATTEMPTS) {
            val id = util.encode(sequence.nextValue())
            try {
                return urlRepository.insert(ShortUrl(shortUrl = id, longUrl = longUrl)).shortUrl
            } catch (e: DuplicateKeyException) {
                logger.warn("Short url id {} is already taken, trying the next one", id)
            }
        }
        throw IllegalStateException("Could not allocate a free short url id after $MAX_ID_ATTEMPTS attempts")
    }

    companion object {
        private const val MAX_ID_ATTEMPTS = 100
    }
}
