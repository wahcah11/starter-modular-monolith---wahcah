package com.wahcah.basicmonolith.common.exception

import com.wahcah.basicmonolith.common.model.response.ApiErrorResponse
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestControllerAdvice

@RestControllerAdvice
class CommonExceptionHandler {
    @ExceptionHandler(PermissionDeniedException::class)
    @ResponseStatus(HttpStatus.FORBIDDEN)
    fun handlePermissionDenied(exception: PermissionDeniedException) = ApiErrorResponse(
        status = HttpStatus.FORBIDDEN.value(),
        message = exception.message ?: "Akses ditolak",
    )
}
