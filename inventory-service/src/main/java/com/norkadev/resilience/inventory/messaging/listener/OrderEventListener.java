package com.norkadev.resilience.inventory.messaging.listener;

import java.nio.charset.StandardCharsets;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import com.norkadev.resilience.inventory.messaging.config.RabbitTopology;
import com.norkadev.resilience.inventory.messaging.event.OrderCancelled;
import com.norkadev.resilience.inventory.messaging.event.OrderCreated;
import com.norkadev.resilience.inventory.service.OrderEventHandler;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

@Component
public class OrderEventListener {

    private static final Logger LOGGER = LoggerFactory.getLogger(OrderEventListener.class);

    private final JsonMapper jsonMapper;
    private final OrderEventHandler orderEventHandler;

    public OrderEventListener(JsonMapper jsonMapper, OrderEventHandler orderEventHandler) {
        this.jsonMapper = jsonMapper;
        this.orderEventHandler = orderEventHandler;
    }

    @RabbitListener(queues = RabbitTopology.ORDER_EVENTS_QUEUE)
    public void onMessage(Message message) {
        String routingKey = message.getMessageProperties().getReceivedRoutingKey();
        String body = new String(message.getBody(), StandardCharsets.UTF_8);

        if (RabbitTopology.ORDER_CREATED_ROUTING_KEY.equals(routingKey)) {
            OrderCreated event = deserialize(body, OrderCreated.class);
            validateOrderCreated(event);
            orderEventHandler.handle(event);
        } else if (RabbitTopology.ORDER_CANCELLED_ROUTING_KEY.equals(routingKey)) {
            OrderCancelled event = deserialize(body, OrderCancelled.class);
            validateOrderCancelled(event);
            orderEventHandler.handle(event);
        } else {
            LOGGER.warn("Rejecting message with unknown routing key: {}", routingKey);
            throw new AmqpRejectAndDontRequeueException("Unknown routing key: " + routingKey);
        }
    }

    private <T> T deserialize(String body, Class<T> targetType) {
        try {
            return jsonMapper.readValue(body, targetType);
        } catch (JacksonException exception) {
            LOGGER.warn("Rejecting malformed JSON message for {}", targetType.getSimpleName(), exception);
            throw new AmqpRejectAndDontRequeueException("Invalid JSON payload", exception);
        }
    }

    private void validateOrderCreated(OrderCreated event) {
        if (event.eventId() == null
                || !"OrderCreated".equals(event.eventType())
                || event.occurredAt() == null
                || event.orderId() == null
                || event.sku() == null || event.sku().isBlank() || event.sku().length() > 64
                || event.quantity() == null || event.quantity() < 1 || event.quantity() > 1000) {
            throw new AmqpRejectAndDontRequeueException("Invalid OrderCreated payload: " + event);
        }
    }

    private void validateOrderCancelled(OrderCancelled event) {
        if (event.eventId() == null
                || !"OrderCancelled".equals(event.eventType())
                || event.occurredAt() == null
                || event.orderId() == null
                || event.sku() == null || event.sku().isBlank() || event.sku().length() > 64
                || event.quantity() == null || event.quantity() < 1 || event.quantity() > 1000) {
            throw new AmqpRejectAndDontRequeueException("Invalid OrderCancelled payload: " + event);
        }
    }
}
