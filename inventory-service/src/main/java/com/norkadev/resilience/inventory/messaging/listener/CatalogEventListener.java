package com.norkadev.resilience.inventory.messaging.listener;

import java.nio.charset.StandardCharsets;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import com.norkadev.resilience.inventory.messaging.config.RabbitTopology;
import com.norkadev.resilience.inventory.messaging.event.ProductEvent;
import com.norkadev.resilience.inventory.service.CatalogEventHandler;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

@Component
public class CatalogEventListener {

    private static final Logger LOGGER = LoggerFactory.getLogger(CatalogEventListener.class);

    private final JsonMapper jsonMapper;
    private final CatalogEventHandler catalogEventHandler;

    public CatalogEventListener(JsonMapper jsonMapper, CatalogEventHandler catalogEventHandler) {
        this.jsonMapper = jsonMapper;
        this.catalogEventHandler = catalogEventHandler;
    }

    @RabbitListener(queues = RabbitTopology.CATALOG_EVENTS_QUEUE)
    public void onMessage(Message message) {
        String routingKey = message.getMessageProperties().getReceivedRoutingKey();
        String expectedType = expectedEventType(routingKey);

        ProductEvent event = deserialize(new String(message.getBody(), StandardCharsets.UTF_8));
        validate(event, expectedType);

        if (RabbitTopology.PRODUCT_CREATED_ROUTING_KEY.equals(routingKey)) {
            catalogEventHandler.handleCreated(event);
        } else {
            catalogEventHandler.handleUpdated(event);
        }
    }

    private String expectedEventType(String routingKey) {
        if (RabbitTopology.PRODUCT_CREATED_ROUTING_KEY.equals(routingKey)) {
            return "ProductCreated";
        }
        if (RabbitTopology.PRODUCT_UPDATED_ROUTING_KEY.equals(routingKey)) {
            return "ProductUpdated";
        }
        LOGGER.warn("Rejecting catalog message with unknown routing key: {}", routingKey);
        throw new AmqpRejectAndDontRequeueException("Unknown routing key: " + routingKey);
    }

    private ProductEvent deserialize(String body) {
        try {
            return jsonMapper.readValue(body, ProductEvent.class);
        } catch (JacksonException exception) {
            LOGGER.warn("Rejecting malformed JSON message for ProductEvent", exception);
            throw new AmqpRejectAndDontRequeueException("Invalid JSON payload", exception);
        }
    }

    private void validate(ProductEvent event, String expectedType) {
        if (event.eventId() == null
                || !expectedType.equals(event.eventType())
                || event.occurredAt() == null
                || event.sku() == null || event.sku().isBlank() || event.sku().length() > 64) {
            throw new AmqpRejectAndDontRequeueException("Invalid " + expectedType + " payload");
        }
    }
}
