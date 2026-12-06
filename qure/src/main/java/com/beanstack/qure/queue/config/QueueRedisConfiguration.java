
package com.beanstack.qure.queue.config;

import com.beanstack.qure.queue.infrastructure.redis.QueueRedisSubscriber;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.listener.ChannelTopic;
import org.springframework.data.redis.listener.RedisMessageListenerContainer;

@Configuration
@RequiredArgsConstructor
@EnableConfigurationProperties(QueueRedisProperties.class)
public class QueueRedisConfiguration {

    private final QueueRedisProperties properties;

    @Bean
    public ChannelTopic queueUpdatesTopic() {
        return new ChannelTopic(properties.channel());
    }

    @Bean
    public RedisMessageListenerContainer queueRedisListenerContainer(
            RedisConnectionFactory connectionFactory,
            QueueRedisSubscriber subscriber,
            ChannelTopic queueUpdatesTopic
    ) {

        RedisMessageListenerContainer container =
                new RedisMessageListenerContainer();

        container.setConnectionFactory(connectionFactory);

        container.addMessageListener(
                subscriber,
                queueUpdatesTopic
        );

        return container;
    }
}
