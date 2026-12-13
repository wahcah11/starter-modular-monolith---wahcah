package com.wahcah.basicmonolith.common.security

import com.wahcah.basicmonolith.common.exception.PermissionDeniedException
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.web.method.HandlerMethod
import org.springframework.web.servlet.HandlerInterceptor

class PermissionCheckInterceptor : HandlerInterceptor {
    override fun preHandle(request: HttpServletRequest, response: HttpServletResponse, handler: Any): Boolean {
        if (handler !is HandlerMethod) {
            return true
        }

        val requirement = handler.getMethodAnnotation(RequirePermission::class.java)
            ?: handler.beanType.getAnnotation(RequirePermission::class.java)
            ?: return true

        val granted = SecurityContextHolder.getContext().authentication
            ?.authorities
            ?.map { it.authority }
            ?.toSet()
            .orEmpty()

        if (!granted.containsAll(requirement.value.toList())) {
            throw PermissionDeniedException()
        }

        return true
    }
}
