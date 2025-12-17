package com.advance.springboot.configs;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.Executor;
import java.util.concurrent.ThreadPoolExecutor;

@Configuration
@EnableAsync
public class AsyncConfig{
    @Bean(name = "taskExecutor")   // default executor for @Async, Spring Boot automatically uses a bean named taskExecutor as the default executor for @Async
    public Executor taskExecutor() {

        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();

        executor.setCorePoolSize(10);        // min threads
        executor.setMaxPoolSize(50);         // max threads
        executor.setQueueCapacity(100);      // task queue
        executor.setKeepAliveSeconds(60);    // idle timeout
        executor.setThreadNamePrefix("PTS-custom-async-");

        executor.setRejectedExecutionHandler(
                new ThreadPoolExecutor.CallerRunsPolicy()
        );

        executor.initialize();
        return executor;
    }
}
