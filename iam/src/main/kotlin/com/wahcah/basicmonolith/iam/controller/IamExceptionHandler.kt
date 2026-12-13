package com.wahcah.basicmonolith.iam.controller

import com.wahcah.basicmonolith.common.model.response.ApiErrorResponse
import com.wahcah.basicmonolith.iam.exception.InvalidCredentialsException
import com.wahcah.basicmonolith.iam.exception.PermissionAlreadyExistsException
import com.wahcah.basicmonolith.iam.exception.ResourceNotFoundException
import com.wahcah.basicmonolith.iam.exception.RoleAlreadyExistsException
import com.wahcah.basicmonolith.iam.exception.UserAlreadyExistsException
import org.springframework.http.HttpStatus
import org.springframework.http.converter.HttpMessageNotReadableException
import org.springframework.web.bind.MethodArgumentNotValidException
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestControllerAdvice

@RestControllerAdvice(basePackageClasses = [AuthController::class])
class IamExceptionHandler {
    @ExceptionHandler(UserAlreadyExistsException::class)
    @ResponseStatus(HttpStatus.CONFLICT)
    fun handleUserAlreadyExists(exception: UserAlreadyExistsException) = ApiErrorResponse(
        status = HttpStatus.CONFLICT.value(),
        message = exception.message ?: "User sudah terdaftar",
    )

    @ExceptionHandler(ResourceNotFoundException::class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    fun handleNotFound(exception: ResourceNotFoundException) = ApiErrorResponse(
        status = HttpStatus.NOT_FOUND.value(),
        message = exception.message ?: "Data tidak ditemukan",
    )

    @ExceptionHandler(RoleAlreadyExistsException::class, PermissionAlreadyExistsException::class)
    @ResponseStatus(HttpStatus.CONFLICT)
    fun handleAlreadyExists(exception: RuntimeException) = ApiErrorResponse(
        status = HttpStatus.CONFLICT.value(),
        message = exception.message ?: "Data sudah terdaftar",
    )

    @ExceptionHandler(InvalidCredentialsException::class)
    @ResponseStatus(HttpStatus.UNAUTHORIZED)
    fun handleInvalidCredentials(exception: InvalidCredentialsException) = ApiErrorResponse(
        status = HttpStatus.UNAUTHORIZED.value(),
        message = exception.message ?: "Kredensial tidak valid",
    )

    @ExceptionHandler(MethodArgumentNotValidException::class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    fun handleValidation(exception: MethodArgumentNotValidException): ApiErrorResponse {
        val fieldErrors = exception.bindingResult.fieldErrors.associate { error ->
            error.field to (error.defaultMessage ?: "Nilai tidak valid")
        }

        return ApiErrorResponse(
            status = HttpStatus.BAD_REQUEST.value(),
            message = "Validasi request gagal",
            fieldErrors = fieldErrors,
        )
    }

    @ExceptionHandler(HttpMessageNotReadableException::class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    fun handleUnreadableMessage() = ApiErrorResponse(
        status = HttpStatus.BAD_REQUEST.value(),
        message = "Format JSON request tidak valid",
    )
}
