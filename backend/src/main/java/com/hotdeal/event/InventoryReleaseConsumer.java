package com.hotdeal.event;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hotdeal.event.payload.InventoryReleaseRequestedEvent;
import com.hotdeal.inventory.InventoryService;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class InventoryReleaseConsumer {
    private static final String CONSUMER_GROUP = "hotdeal-inventory-release";

    private final ObjectMapper objectMapper;
    private final InventoryService inventoryService;
    private final EventLogService eventLogService;

    public InventoryReleaseConsumer(ObjectMapper objectMapper, InventoryService inventoryService, EventLogService eventLogService) {
        this.objectMapper = objectMapper;
        this.inventoryService = inventoryService;
        this.eventLogService = eventLogService;
    }

    @KafkaListener(topics = TopicNames.INVENTORY_RELEASE_REQUESTED, groupId = CONSUMER_GROUP)
    public void onInventoryReleaseRequested(String payload) throws Exception {
        InventoryReleaseRequestedEvent event = objectMapper.readValue(payload, InventoryReleaseRequestedEvent.class);
        if (eventLogService.alreadyProcessed(event.eventId(), CONSUMER_GROUP)) {
            return;
        }
        try {
            inventoryService.release(event.orderId(), event.dealId(), event.userId(), event.quantity());
            eventLogService.success(event.eventId(), TopicNames.INVENTORY_RELEASE_REQUESTED, CONSUMER_GROUP);
        } catch (RuntimeException exception) {
            eventLogService.failure(event.eventId(), TopicNames.INVENTORY_RELEASE_REQUESTED, CONSUMER_GROUP, exception);
            throw exception;
        }
    }
}
