package com.wahcah.basicmonolith.iam.exception

class UserAlreadyExistsException : RuntimeException("Email atau username sudah terdaftar")

class InvalidCredentialsException : RuntimeException("Email/username atau password salah")

class ResourceNotFoundException(message: String) : RuntimeException(message)

class RoleAlreadyExistsException : RuntimeException("Kode role sudah terdaftar")

class PermissionAlreadyExistsException : RuntimeException("Kode permission sudah terdaftar")
