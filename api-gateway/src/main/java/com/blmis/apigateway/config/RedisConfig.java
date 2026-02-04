package com.blmis.apigateway.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.connection.RedisStandaloneConfiguration;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;

// @Configuration  // Commented out temporarily for POC testing
public class RedisConfig {

    @Value("${REDIS_HOST:${spring.redis.host:valkey}}")
    private String redisHost;

    @Value("${REDIS_PORT:${spring.redis.port:6379}}")
    private int redisPort;

    @Value("${REDIS_PASSWORD:${spring.redis.password:}}")
    private String redisPassword;

    @Bean
    @Primary
    public RedisConnectionFactory redisConnectionFactory() {
        String host = System.getenv("REDIS_HOST");
        if (host == null || host.isEmpty()) {
            host = redisHost;
        }
        
        String portStr = System.getenv("REDIS_PORT");
        int port = redisPort;
        if (portStr != null && !portStr.isEmpty()) {
            port = Integer.parseInt(portStr);
        }
        
        RedisStandaloneConfiguration config = new RedisStandaloneConfiguration();
        config.setHostName(host);
        config.setPort(port);
        
        String password = System.getenv("REDIS_PASSWORD");
        if (password == null || password.isEmpty()) {
            password = redisPassword;
        }
        if (password != null && !password.isEmpty()) {
            config.setPassword(password);
        }
        
        LettuceConnectionFactory factory = new LettuceConnectionFactory(config);
        factory.afterPropertiesSet();
        return factory;
    }
}

