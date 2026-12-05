package com.norkadev.resilience.inventory.messaging.config;

import org.aopalliance.aop.Advice;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.annotation.EnableRabbit;
import org.springframework.amqp.rabbit.config.RetryInterceptorBuilder;
import org.springframework.amqp.rabbit.config.SimpleRabbitListenerContainerFactory;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.retry.RejectAndDontRequeueRecoverer;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.amqp.autoconfigure.SimpleRabbitListenerContainerFactoryConfigurer;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

import com.norkadev.resilience.inventory.outbox.OutboxProperties;

@Configuration
@EnableRabbit
@EnableScheduling
@EnableConfigurationProperties({ MessagingRetryProperties.class, OutboxProperties.class })
public class RabbitMessagingConfiguration {

    @Bean
    TopicExchange orderEventsExchange() {
        return new TopicExchange(RabbitTopology.ORDERS_EVENTS_EXCHANGE, true, false);
    }

    @Bean
    TopicExchange inventoryEventsExchange() {
        return new TopicExchange(RabbitTopology.INVENTORY_EVENTS_EXCHANGE, true, false);
    }

    @Bean
    public TopicExchange catalogEventsExchange() {
        return new TopicExchange(RabbitTopology.CATALOG_EVENTS_EXCHANGE, true, false);
    }

    @Bean
    DirectExchange orderEventsDeadLetterExchange() {
        return new DirectExchange(RabbitTopology.ORDER_EVENTS_DLX, true, false);
    }

    @Bean
    public DirectExchange catalogEventsDeadLetterExchange() {
        return new DirectExchange(RabbitTopology.CATALOG_EVENTS_DLX, true, false);
    }

    @Bean
    Queue orderEventsQueue() {
        return QueueBuilder.durable(RabbitTopology.ORDER_EVENTS_QUEUE)
                .deadLetterExchange(RabbitTopology.ORDER_EVENTS_DLX)
                .deadLetterRoutingKey(RabbitTopology.ORDER_EVENTS_QUEUE)
                .build();
    }

    @Bean
    public Queue catalogEventsQueue() {
        return QueueBuilder.durable(RabbitTopology.CATALOG_EVENTS_QUEUE)
                .deadLetterExchange(RabbitTopology.CATALOG_EVENTS_DLX)
                .deadLetterRoutingKey(RabbitTopology.CATALOG_EVENTS_QUEUE)
                .build();
    }

    @Bean
    Queue orderEventsDeadLetterQueue() {
        return QueueBuilder.durable(RabbitTopology.ORDER_EVENTS_DLQ).build();
    }

    @Bean
    public Queue catalogEventsDeadLetterQueue() {
        return QueueBuilder.durable(RabbitTopology.CATALOG_EVENTS_DLQ).build();
    }

    @Bean
    Binding orderEventsBinding(
            @Qualifier("orderEventsQueue") Queue orderEventsQueue,
            @Qualifier("orderEventsExchange") TopicExchange orderEventsExchange) {
        return BindingBuilder.bind(orderEventsQueue)
                .to(orderEventsExchange)
                .with(RabbitTopology.ORDER_EVENTS_BINDING_KEY);
    }

    @Bean
    public Binding catalogEventsBinding(
            @Qualifier("catalogEventsQueue") Queue catalogEventsQueue,
            @Qualifier("catalogEventsExchange") TopicExchange catalogEventsExchange) {
        return BindingBuilder.bind(catalogEventsQueue)
                .to(catalogEventsExchange)
                .with(RabbitTopology.CATALOG_EVENTS_BINDING_KEY);
    }

    @Bean
    Binding orderEventsDeadLetterBinding(
            @Qualifier("orderEventsDeadLetterQueue") Queue orderEventsDeadLetterQueue,
            DirectExchange orderEventsDeadLetterExchange) {
        return BindingBuilder.bind(orderEventsDeadLetterQueue)
                .to(orderEventsDeadLetterExchange)
                .with(RabbitTopology.ORDER_EVENTS_QUEUE);
    }

    @Bean
    public Binding catalogEventsDeadLetterBinding(
            @Qualifier("catalogEventsDeadLetterQueue") Queue catalogEventsDeadLetterQueue,
            @Qualifier("catalogEventsDeadLetterExchange") DirectExchange catalogEventsDeadLetterExchange) {
        return BindingBuilder.bind(catalogEventsDeadLetterQueue)
                .to(catalogEventsDeadLetterExchange)
                .with(RabbitTopology.CATALOG_EVENTS_QUEUE);
    }

    @Bean
    Advice messagingRetryAdvice(MessagingRetryProperties retry) {
        return RetryInterceptorBuilder.stateless()
                .configureRetryPolicy(policy -> policy
                        .maxRetries(retry.maxAttempts() - 1)
                        .delay(retry.initialDelay())
                        .multiplier(retry.multiplier())
                        .maxDelay(retry.maxDelay())
                        .excludes(AmqpRejectAndDontRequeueException.class))
                .recoverer(new RejectAndDontRequeueRecoverer())
                .build();
    }

    @Bean
    SimpleRabbitListenerContainerFactory rabbitListenerContainerFactory(
            SimpleRabbitListenerContainerFactoryConfigurer configurer,
            ConnectionFactory connectionFactory,
            Advice messagingRetryAdvice) {
        SimpleRabbitListenerContainerFactory factory = new SimpleRabbitListenerContainerFactory();
        configurer.configure(factory, connectionFactory);
        factory.setAdviceChain(messagingRetryAdvice);
        return factory;
    }
}