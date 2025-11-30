package com.fintech.transaction.messaging;

import com.fintech.transaction.dto.PaymentEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
@Slf4j
public class PaymentEventListener {

    @RabbitListener(queues = "${rabbitmq.queue.notification}")
    public void handleNotificationEvent(PaymentEvent event) {
        log.info("=== NOTIFICATION SERVICE ===");
        log.info("Received notification event for transaction: {}", event.getTransactionReference());
        log.info("Sending email/SMS notification for {} transfer", event.getType());
        log.info("Amount: {} {}", event.getAmount(), event.getCurrency());
        log.info("From: {} To: {}", event.getFromAccount(), event.getToAccount());
        log.info("Status: {}", event.getStatus());

        // Simulate notification sending
        try {
            Thread.sleep(100); // Simulate processing
            log.info("Notification sent successfully!");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    @RabbitListener(queues = "${rabbitmq.queue.ledger}")
    public void handleLedgerEvent(PaymentEvent event) {
        log.info("=== LEDGER SERVICE ===");
        log.info("Received ledger event for transaction: {}", event.getTransactionReference());
        log.info("Updating ledger for transaction type: {}", event.getType());
        log.info("Recording: {} {} from {} to {}",
                event.getAmount(), event.getCurrency(),
                event.getFromAccount(), event.getToAccount());

        // Simulate ledger update
        try {
            Thread.sleep(100); // Simulate processing
            log.info("Ledger updated successfully!");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
