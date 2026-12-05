package norkadev.com.catalog_service.messaging.listener;

import java.nio.charset.StandardCharsets;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import norkadev.com.catalog_service.messaging.config.RabbitTopology;
import norkadev.com.catalog_service.messaging.event.ProductEvent;
import norkadev.com.catalog_service.search.ProductIndexEventHandler;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

@Component
public class ProductIndexEventListener {

    private static final Logger LOGGER = LoggerFactory.getLogger(ProductIndexEventListener.class);

    private final JsonMapper jsonMapper;
    private final ProductIndexEventHandler indexEventHandler;

    public ProductIndexEventListener(JsonMapper jsonMapper, ProductIndexEventHandler indexEventHandler) {
        this.jsonMapper = jsonMapper;
        this.indexEventHandler = indexEventHandler;
    }

    @RabbitListener(queues = RabbitTopology.CATALOG_EVENTS_QUEUE)
    public void onMessage(Message message) {
        String routingKey = message.getMessageProperties().getReceivedRoutingKey();
        String expectedType = expectedEventType(routingKey);

        ProductEvent event = deserialize(new String(message.getBody(), StandardCharsets.UTF_8));
        validate(event, expectedType);

        indexEventHandler.handle(event);
    }

    private String expectedEventType(String routingKey) {
        if (RabbitTopology.PRODUCT_CREATED_ROUTING_KEY.equals(routingKey)) {
            return "ProductCreated";
        }
        if (RabbitTopology.PRODUCT_UPDATED_ROUTING_KEY.equals(routingKey)) {
            return "ProductUpdated";
        }
        LOGGER.warn("Rejecting catalog event with unknown routing key: {}", routingKey);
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
                || event.productId() == null
                || event.sku() == null || event.sku().isBlank()
                || event.name() == null || event.name().isBlank()
                || event.category() == null || event.category().isBlank()
                || event.price() == null) {
            throw new AmqpRejectAndDontRequeueException("Invalid " + expectedType + " payload");
        }
    }
}
