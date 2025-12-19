package com.streamguard.config;

import java.util.concurrent.Executor;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.CustomizableThreadFactory;

@Configuration
public class AsyncConfig {

    @Bean
    public Executor processingExecutor(
            @Value("${streamguard.worker-threads:8}") int threads,
            @Value("${streamguard.queue.max-size:5000}") int queueSize) {
        LinkedBlockingQueue<Runnable> queue = new LinkedBlockingQueue<>(queueSize);
        return new ThreadPoolExecutor(
                threads,
                threads,
                60L,
                TimeUnit.SECONDS,
                queue,
                new CustomizableThreadFactory("sg-worker-"),
                new ThreadPoolExecutor.AbortPolicy());
    }
}
