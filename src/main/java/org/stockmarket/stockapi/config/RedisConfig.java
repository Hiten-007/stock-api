package org.stockmarket.stockapi.config;

// Use the modern format-specific JSON Mapper interface for Jackson 3
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.cfg.DateTimeFeature;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.serializer.GenericJacksonJsonRedisSerializer;
import org.springframework.data.redis.serializer.StringRedisSerializer;

@Configuration
public class RedisConfig {

    @Bean
    public RedisTemplate<String, Object> redisTemplate(RedisConnectionFactory connectionFactory) {

        // 1. Leverage the modern builder sequence for Jackson 3 immutable mappers
        JsonMapper mapper = JsonMapper.builder()
                // JavaTimeModule is auto-loaded by the JDK service loader;
                // We use DateTimeFeature directly to control ISO-8601 properties
                .disable(DateTimeFeature.WRITE_DATES_AS_TIMESTAMPS)
                .build();

        // 2. Supply your explicit, custom-configured Mapper directly into the serializer
        GenericJacksonJsonRedisSerializer valueSerializer = new GenericJacksonJsonRedisSerializer(mapper);

        RedisTemplate<String, Object> template = new RedisTemplate<>();
        template.setConnectionFactory(connectionFactory);

        // 3. Complete binding operations
        template.setKeySerializer(new StringRedisSerializer());
        template.setHashKeySerializer(new StringRedisSerializer());
        template.setValueSerializer(valueSerializer);
        template.setHashValueSerializer(valueSerializer);

        template.afterPropertiesSet();
        return template;
    }
}
