package com.blmis.iamservice.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.connection.RedisStandaloneConfiguration;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.serializer.GenericJackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.StringRedisSerializer;

// @Configuration  // Commented out temporarily for POC testing
public class RedisConfig {

    private static final Logger log = LoggerFactory.getLogger(RedisConfig.class);

    @Value("${spring.redis.host:${REDIS_HOST:valkey}}")
    private String redisHost;

    @Value("${spring.redis.port:${REDIS_PORT:6379}}")
    private int redisPort;

    @Value("${spring.redis.password:${REDIS_PASSWORD:}}")
    private String redisPassword;

    @Bean
    @Primary
    public RedisConnectionFactory redisConnectionFactory() {
        // Priority: Environment variable > @Value from application.yml > default
        String host = System.getenv("REDIS_HOST");
        if (host == null || host.isEmpty()) {
            host = redisHost != null ? redisHost : "valkey";
        }
        
        String portStr = System.getenv("REDIS_PORT");
        int port = redisPort;
        if (portStr != null && !portStr.isEmpty()) {
            try {
                port = Integer.parseInt(portStr);
            } catch (NumberFormatException e) {
                log.warn("Invalid REDIS_PORT: {}, using default {}", portStr, redisPort);
            }
        }
        
        String password = System.getenv("REDIS_PASSWORD");
        if (password == null || password.isEmpty()) {
            password = redisPassword;
        }
        
        log.error("=== REDIS CONFIG BEAN CREATED: host={}, port={}, env REDIS_HOST={} ===", 
                  host, port, System.getenv("REDIS_HOST"));
        
        RedisStandaloneConfiguration config = new RedisStandaloneConfiguration();
        config.setHostName(host);
        config.setPort(port);
        if (password != null && !password.isEmpty()) {
            config.setPassword(password);
        }
        
        LettuceConnectionFactory factory = new LettuceConnectionFactory(config);
        factory.afterPropertiesSet();
        log.error("=== RedisConnectionFactory created with host: {} ===", config.getHostName());
        return factory;
    }

    @Bean
    public RedisTemplate<String, Object> redisTemplate(RedisConnectionFactory connectionFactory) {
        RedisTemplate<String, Object> template = new RedisTemplate<>();
        template.setConnectionFactory(connectionFactory);
        template.setKeySerializer(new StringRedisSerializer());
        template.setValueSerializer(new GenericJackson2JsonRedisSerializer());
        template.setHashKeySerializer(new StringRedisSerializer());
        template.setHashValueSerializer(new GenericJackson2JsonRedisSerializer());
        return template;
    }
}

