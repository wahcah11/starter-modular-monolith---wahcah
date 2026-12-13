package com.wahcah.basicmonolith.common.model.response

data class ApiErrorResponse(
    val status: Int,
    val message: String,
    val fieldErrors: Map<String, String> = emptyMap(),
)
