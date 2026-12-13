package com.wahcah.basicmonolith.iam.client

interface IamAccessClient {
    fun findActiveUserAuthority(userId: Long): UserAuthority?
}
