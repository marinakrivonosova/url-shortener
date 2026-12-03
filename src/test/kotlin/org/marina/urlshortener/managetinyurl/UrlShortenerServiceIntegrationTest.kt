package org.marina.urlshortener.managetinyurl

import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.assertThrows
import org.marina.urlshortener.errors.PathResolveError
import org.marina.urlshortener.managetinyurl.dto.ShortUrl
import org.marina.urlshortener.managetinyurl.dto.UrlCounter
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.testcontainers.service.connection.ServiceConnection
import org.springframework.data.mongodb.core.MongoTemplate
import org.springframework.data.mongodb.core.query.Query
import org.testcontainers.containers.MongoDBContainer
import org.testcontainers.junit.jupiter.Container
import org.testcontainers.junit.jupiter.Testcontainers
import java.util.concurrent.Callable
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

@Testcontainers
@SpringBootTest
internal class UrlShortenerServiceIntegrationTest {

    @Autowired
    private lateinit var service: UrlShortenerService

    @Autowired
    private lateinit var repo: UrlShortenerRepository

    @Autowired
    private lateinit var mongoTemplate: MongoTemplate

    @BeforeEach
    fun clear() {
        repo.deleteAll()
        // Reset the id sequence too, so every test starts from id 1
        mongoTemplate.remove(Query(), UrlCounter::class.java)
    }

    @AfterTest
    fun cleanDb() {
        repo.deleteAll()
    }

    companion object {
        @Container
        @ServiceConnection
        @JvmStatic
        val mongo = MongoDBContainer("mongo:7.0").withExposedPorts(27017)
    }

    @Test
    fun `when short url created and saved`() {
        val created1 = service.createShortUrl("long-url")
        assertEquals("shorturl.com/1", created1)
        assertEquals("long-url", repo.findById("1").get().longUrl)

        val created2 = service.createShortUrl("another-long-url")
        assertEquals("shorturl.com/2", created2)

        assertEquals("another-long-url", repo.findById("2").get().longUrl)
    }

    @Test
    fun `when short url is found`() {
        val created1 = service.createShortUrl("long-url")
        assertEquals("shorturl.com/1", created1)
        assertEquals("long-url", repo.findById("1").get().longUrl)
        val longUrl = service.resolveShortUrl("1")
        assertEquals("long-url", longUrl)
    }

    @Test
    fun `when short url is not found`() {
        assertThrows<PathResolveError> { service.resolveShortUrl("4") }
    }

    @Test
    fun `when id is already taken it is skipped and the existing mapping is kept`() {
        repo.insert(ShortUrl("1", "existing-long-url"))

        val created = service.createShortUrl("new-long-url")

        assertEquals("shorturl.com/2", created)
        assertEquals("existing-long-url", repo.findById("1").get().longUrl)
        assertEquals("new-long-url", repo.findById("2").get().longUrl)
    }

    @Test
    fun `concurrent requests get unique ids and keep their own mapping`() {
        val requests = 50
        val pool = Executors.newFixedThreadPool(requests)
        try {
            val futures = (1..requests).associateWith { i ->
                pool.submit(Callable { service.createShortUrl("long-url-$i") })
            }
            val created = futures.mapValues { (_, future) -> future.get(30, TimeUnit.SECONDS) }

            assertEquals(requests, created.values.toSet().size, "every request must get a distinct short url")
            assertEquals(requests.toLong(), repo.count())
            created.forEach { (i, shortUrl) ->
                assertEquals("long-url-$i", service.resolveShortUrl(shortUrl.removePrefix("shorturl.com/")))
            }
        } finally {
            pool.shutdownNow()
        }
    }
}
