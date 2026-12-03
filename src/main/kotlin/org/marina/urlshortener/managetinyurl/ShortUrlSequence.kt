package org.marina.urlshortener.managetinyurl

import org.marina.urlshortener.managetinyurl.dto.UrlCounter
import org.springframework.data.mongodb.core.FindAndModifyOptions
import org.springframework.data.mongodb.core.MongoTemplate
import org.springframework.data.mongodb.core.query.Criteria
import org.springframework.data.mongodb.core.query.Query
import org.springframework.data.mongodb.core.query.Update
import org.springframework.stereotype.Component

/**
 * Atomic, monotonically increasing counter stored in MongoDB.
 * Each call reserves a new value in a single operation, so concurrent callers never receive the same one.
 */
@Component
class ShortUrlSequence(private val mongoTemplate: MongoTemplate) {

    fun nextValue(): Long {
        val counter = mongoTemplate.findAndModify(
            Query(Criteria.where("_id").`is`(COUNTER_ID)),
            Update().inc("seq", 1L),
            FindAndModifyOptions.options().returnNew(true).upsert(true),
            UrlCounter::class.java
        )
        return requireNotNull(counter) { "Counter '$COUNTER_ID' was not created" }.seq
    }

    companion object {
        const val COUNTER_ID = "shortUrl"
    }
}
