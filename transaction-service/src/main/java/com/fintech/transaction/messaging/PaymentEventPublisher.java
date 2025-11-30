package com.fintech.transaction.messaging;

import com.fintech.transaction.dto.PaymentEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class PaymentEventPublisher {

    private final RabbitTemplate rabbitTemplate;

    @Value("${rabbitmq.exchange.payment}")
    private String paymentExchange;

    @Value("${rabbitmq.routing-key.notification}")
    private String notificationRoutingKey;

    @Value("${rabbitmq.routing-key.ledger}")
    private String ledgerRoutingKey;

    public void publishNotificationEvent(PaymentEvent event) {
        log.info("Publishing notification event for transaction: {}", event.getTransactionReference());
        rabbitTemplate.convertAndSend(paymentExchange, notificationRoutingKey, event);
        log.info("Notification event published successfully");
    }

    public void publishLedgerEvent(PaymentEvent event) {
        log.info("Publishing ledger event for transaction: {}", event.getTransactionReference());
        rabbitTemplate.convertAndSend(paymentExchange, ledgerRoutingKey, event);
        log.info("Ledger event published successfully");
    }
}
