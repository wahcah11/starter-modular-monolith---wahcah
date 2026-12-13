package com.wahcah.basicmonolith.iam.config

import com.github.benmanes.caffeine.cache.Caffeine
import com.wahcah.basicmonolith.iam.service.IamAccessClientImpl
import org.springframework.boot.context.properties.ConfigurationProperties
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.cache.CacheManager
import org.springframework.cache.annotation.EnableCaching
import org.springframework.cache.caffeine.CaffeineCacheManager
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import java.time.Duration

@Configuration
@EnableCaching
@EnableConfigurationProperties(IamAccessCacheProperties::class)
class IamCacheConfig {
    @Bean
    fun cacheManager(properties: IamAccessCacheProperties): CacheManager =
        CaffeineCacheManager(IamAccessClientImpl.ACCESS_CACHE_NAME).apply {
            setCaffeine(Caffeine.newBuilder().expireAfterWrite(properties.ttl))
        }
}

@ConfigurationProperties(prefix = "iam.access-cache")
data class IamAccessCacheProperties(
    val ttl: Duration = Duration.ofMinutes(5),
)
