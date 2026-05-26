package com.example.payment.Consumer;

import com.example.payment.Dto.TripResponseDto;
import com.example.payment.Model.PaymentStatus;
import com.example.payment.Model.Transaction;
import com.example.payment.Repository.TransactionRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class TripCompletedConsumer {

    private final TransactionRepository transactionRepository;
    private final ObjectMapper objectMapper;

    public TripCompletedConsumer(TransactionRepository transactionRepository, ObjectMapper objectMapper) {
        this.transactionRepository = transactionRepository;
        this.objectMapper = objectMapper;
    }

    @KafkaListener(topics = "trip-completed", groupId = "payment-group")
    public void consumeTripCompleted(String message) {
        try {
            TripResponseDto trip = objectMapper.readValue(message, TripResponseDto.class);
            System.out.println("[PAYMENTS] Processing payment for Trip: " + trip.getId() + ", Rider: " + trip.getRiderId());

            // 1. Mock charging Stripe
            String stripeChargeId = "ch_" + UUID.randomUUID().toString().substring(0, 18);
            System.out.println("[STRIPE] Charging card for Rider " + trip.getRiderId() + " in amount: $" + trip.getFare());

            // Simulate successful payment (99% success rate)
            PaymentStatus paymentStatus = PaymentStatus.SUCCESS;

            // 2. Save Transaction in database
            Transaction transaction = Transaction.builder()
                    .tripId(trip.getId())
                    .riderId(trip.getRiderId())
                    .driverId(trip.getDriverId())
                    .amount(trip.getFare())
                    .status(paymentStatus)
                    .stripeChargeId(stripeChargeId)
                    .build();

            Transaction savedTx = transactionRepository.save(transaction);
            System.out.println("[PAYMENTS] Transaction recorded successfully. ID: " + savedTx.getId() + 
                    ", Status: " + savedTx.getStatus() + ", Stripe Charge ID: " + savedTx.getStripeChargeId());

            // In production, we'd fire a PaymentSuccessEvent to Kafka for notifications/invoicing.

        } catch (Exception e) {
            System.err.println("[PAYMENTS] Error processing completion payment: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
