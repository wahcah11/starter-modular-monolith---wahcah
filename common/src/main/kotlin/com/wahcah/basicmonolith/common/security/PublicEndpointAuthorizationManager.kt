package com.wahcah.basicmonolith.common.security

import jakarta.servlet.http.HttpServletRequest
import org.springframework.security.authentication.AnonymousAuthenticationToken
import org.springframework.security.authorization.AuthorizationDecision
import org.springframework.security.authorization.AuthorizationManager
import org.springframework.security.authorization.AuthorizationResult
import org.springframework.security.core.Authentication
import org.springframework.security.web.access.intercept.RequestAuthorizationContext
import org.springframework.stereotype.Component
import org.springframework.web.method.HandlerMethod
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping
import java.util.function.Supplier

@Component
class PublicEndpointAuthorizationManager(
    private val requestMappingHandlerMapping: RequestMappingHandlerMapping,
) : AuthorizationManager<RequestAuthorizationContext> {
    override fun authorize(
        authentication: Supplier<out Authentication?>,
        context: RequestAuthorizationContext,
    ): AuthorizationResult {
        if (isPublic(context.request)) {
            return AuthorizationDecision(true)
        }

        val current = authentication.get()
        return AuthorizationDecision(current != null && current !is AnonymousAuthenticationToken && current.isAuthenticated)
    }

    private fun isPublic(request: HttpServletRequest): Boolean {
        val handlerMethod = requestMappingHandlerMapping.getHandler(request)?.handler as? HandlerMethod
            ?: return false

        return handlerMethod.hasMethodAnnotation(Public::class.java) ||
            handlerMethod.beanType.isAnnotationPresent(Public::class.java)
    }
}
