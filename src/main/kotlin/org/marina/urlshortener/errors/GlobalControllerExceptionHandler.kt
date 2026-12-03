package org.marina.urlshortener.errors

import org.marina.urlshortener.util.getLogger
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler

@RestControllerAdvice
class GlobalControllerExceptionHandler : ResponseEntityExceptionHandler() {

    private val logger = getLogger(GlobalControllerExceptionHandler::class.java)

    @ExceptionHandler(InvalidUrlError::class)
    fun handleInvalidUrl(e: InvalidUrlError): ResponseEntity<ApiError> =
        ResponseEntity.status(HttpStatus.BAD_REQUEST).body(ApiError(e.message))

    @ExceptionHandler(PathResolveError::class)
    fun handlePathNotResolved(e: PathResolveError): ResponseEntity<ApiError> =
        ResponseEntity.status(HttpStatus.NOT_FOUND).body(ApiError(e.message))

    /** Last resort: never leak internal exception messages to clients. */
    @ExceptionHandler(Exception::class)
    fun handleUnexpected(e: Exception): ResponseEntity<ApiError> {
        logger.error("Unexpected error while handling request", e)
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
            .body(ApiError("Internal server error"))
    }
}
