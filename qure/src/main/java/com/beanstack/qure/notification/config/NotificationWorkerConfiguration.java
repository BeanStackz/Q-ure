
package com.beanstack.qure.notification.config;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.Executor;

@Configuration
@EnableConfigurationProperties({
        NotificationProperties.class,
        NotificationRetryProperties.class
})
public class NotificationWorkerConfiguration {

    @Bean
    @Qualifier("notificationExecutor")
    public Executor notificationExecutor(
            NotificationProperties properties
    ) {

        ThreadPoolTaskExecutor executor =
                new ThreadPoolTaskExecutor();

        executor.setCorePoolSize(
                properties.maxConcurrentJobs()
        );

        executor.setMaxPoolSize(
                properties.maxConcurrentJobs()
        );

        executor.setQueueCapacity(
                properties.batchSize()
        );

        executor.setThreadNamePrefix("qure-email-worker-");

        executor.setWaitForTasksToCompleteOnShutdown(true);

        executor.setAwaitTerminationSeconds(30);

        executor.initialize();

        return executor;
    }
}
