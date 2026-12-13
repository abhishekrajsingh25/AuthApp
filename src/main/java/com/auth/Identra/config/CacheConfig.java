package com.auth.Identra.config;

import com.auth.Identra.dto.response.UserProfileResponse;

import java.time.Duration;

import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.serializer.JacksonJsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext;
import org.springframework.data.redis.serializer.StringRedisSerializer;

@Configuration
@EnableCaching
public class CacheConfig {

    @Bean
    public CacheManager cacheManager(
            RedisConnectionFactory redisConnectionFactory) {

        var profileSerializer =
                new JacksonJsonRedisSerializer<>(
                        UserProfileResponse.class
                );

        RedisCacheConfiguration profileConfig =
                RedisCacheConfiguration.defaultCacheConfig()
                        .prefixCacheNameWith("identra-")
                        .entryTtl(Duration.ofMinutes(15))
                        .enableTimeToIdle()
                        .disableCachingNullValues()
                        .serializeKeysWith(
                                RedisSerializationContext.SerializationPair
                                        .fromSerializer(
                                                new StringRedisSerializer()
                                        )
                        )
                        .serializeValuesWith(
                                RedisSerializationContext.SerializationPair
                                        .fromSerializer(profileSerializer)
                        );

        return RedisCacheManager.builder(redisConnectionFactory)
                .withCacheConfiguration(
                        "userProfiles",
                        profileConfig
                )
                .build();
    }
}
