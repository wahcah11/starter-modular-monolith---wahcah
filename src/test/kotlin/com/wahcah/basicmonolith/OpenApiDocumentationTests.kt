package com.wahcah.basicmonolith

import com.wahcah.basicmonolith.config.OpenApiConfig
import com.wahcah.basicmonolith.iam.controller.AuthController
import com.wahcah.basicmonolith.iam.service.AuthService
import com.wahcah.basicmonolith.iam.service.PermissionService
import com.wahcah.basicmonolith.iam.service.RolePermissionService
import com.wahcah.basicmonolith.iam.service.RoleService
import com.wahcah.basicmonolith.iam.service.UserRoleService
import org.hamcrest.Matchers.containsString
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.http.MediaType
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.content
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.header
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status

@SpringBootTest(classes = [OpenApiDocumentationTests.TestApplication::class])
@AutoConfigureMockMvc(addFilters = false)
@ActiveProfiles("test")
class OpenApiDocumentationTests {
    @Autowired
    private lateinit var mockMvc: MockMvc

    @MockitoBean
    private lateinit var authService: AuthService

    @MockitoBean
    private lateinit var roleService: RoleService

    @MockitoBean
    private lateinit var permissionService: PermissionService

    @MockitoBean
    private lateinit var userRoleService: UserRoleService

    @MockitoBean
    private lateinit var rolePermissionService: RolePermissionService

    @Test
    fun `dokumentasi IAM dibuat otomatis dari controller dan model`() {
        mockMvc.perform(get("/v3/api-docs/iam"))
            .andExpect(status().isOk)
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
            .andExpect(jsonPath("$.info.title").value("Basic Monolith API"))
            .andExpect(jsonPath("$.info.version").value("1.0.0"))
            .andExpect(jsonPath("$['paths']['/api/iam/auth/register']['post']").exists())
            .andExpect(jsonPath("$['paths']['/api/iam/auth/login']['post']").exists())
            .andExpect(jsonPath("$['paths']['/api/iam/roles']['post']").exists())
            .andExpect(jsonPath("$['paths']['/api/iam/users/{userId}/roles/{roleId}']['put']").exists())
            .andExpect(jsonPath("$['paths']['/api/iam/roles/{roleId}/permissions/{permissionId}']['delete']").exists())
            .andExpect(jsonPath("$.components.schemas.RegisterRequest").exists())
            .andExpect(jsonPath("$.components.schemas.RoleRequest").exists())
            .andExpect(jsonPath("$.components.schemas.PermissionResponse").exists())
    }

    @Test
    fun `dokumentasi global tetap menyediakan seluruh endpoint`() {
        mockMvc.perform(get("/v3/api-docs"))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.info.title").value("Basic Monolith API"))
            .andExpect(jsonPath("$['paths']['/api/iam/permissions']['get']").exists())
    }

    @Test
    fun `swagger UI tersedia`() {
        mockMvc.perform(get("/swagger-ui.html"))
            .andExpect(status().is3xxRedirection)
            .andExpect(header().string("Location", containsString("/swagger-ui/index.html")))

        mockMvc.perform(get("/swagger-ui/index.html"))
            .andExpect(status().isOk)
            .andExpect(content().string(containsString("Swagger UI")))
    }

    @SpringBootApplication(
        scanBasePackageClasses = [OpenApiConfig::class, AuthController::class],
        excludeName = [
            "org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration",
            "org.springframework.boot.hibernate.autoconfigure.HibernateJpaAutoConfiguration",
            "org.springframework.boot.data.jpa.autoconfigure.DataJpaRepositoriesAutoConfiguration",
        ],
    )
    class TestApplication
}
