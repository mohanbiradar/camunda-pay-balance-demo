package com.demo.paymybalance.worker;

import io.camunda.zeebe.client.api.response.ActivatedJob;
import io.camunda.zeebe.client.api.worker.JobClient;
import io.camunda.zeebe.spring.client.annotation.JobWorker;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class PaymentWorkers {

    private static final Logger LOG = LoggerFactory.getLogger(PaymentWorkers.class);

    @JobWorker(type = "validate-payment")
    public Map<String, Object> validateDetails(final ActivatedJob job) {
        LOG.info("Worker: Validating payment details...");

        // Retrieve variables
        Map<String, Object> variables = job.getVariablesAsMap();
        String cardNumber = (String) variables.get("cardNumber");
        Double amount = (Double) variables.get("amount");

        // --- DEMO LOGIC ---
        // Scenario 1: Fails immediately if card number starts with '0000'
        boolean isValid = cardNumber != null && !cardNumber.startsWith("0000") && amount != null && amount > 0;

        // Log all variables for debugging/tracking
        LOG.info("  -> Input: Card={}, Amount={}", cardNumber, amount);
        LOG.info("  -> Output: isValid={}", isValid);

        return Map.of("isValid", isValid);
    }

    @JobWorker(type = "anti-fraud-check")
    public Map<String, Object> antiFraudCheck(final ActivatedJob job) {
        LOG.info("Worker: Performing anti-fraud check...");

        // Retrieve variables
        Map<String, Object> variables = job.getVariablesAsMap();
        Double amount = (Double) variables.get("amount");

        // --- DEMO LOGIC ---
        // Scenario 2: Triggers manual review if amount is suspiciously high (e.g., > 900.00)
        boolean isSuspect = amount != null && amount > 900.00;

        // Log all variables for debugging/tracking
        LOG.info("  -> Input: Amount={}", amount);
        LOG.info("  -> Output: isSuspect={}", isSuspect);

        return Map.of("isSuspect", isSuspect);
    }

    @JobWorker(type = "process-payment")
    public void processPayment(final JobClient client, final ActivatedJob job) {
        LOG.info("Worker: Processing payment via external gateway...");

        // Retrieve variables
        Map<String, Object> variables = job.getVariablesAsMap();
        String cardNumber = (String) variables.get("cardNumber");

        LOG.info("  -> Input: Card={}", cardNumber);

        // --- DEMO LOGIC ---
        if (cardNumber != null) {
            if (cardNumber.startsWith("6666")) {
                // Scenario 3: Technical Error - Triggers the Boundary Error Event
                LOG.error("  -> Action: Throwing GATEWAY_ERROR (Card 6666)");
                client.newThrowErrorCommand(job.getKey())
                        .errorCode("GATEWAY_ERROR") // Matches the errorCode in BPMN
                        .errorMessage("Payment gateway API timed out or is unavailable.")
                        .send()
                        .join();
                return;
            } else if (cardNumber.startsWith("5555")) {
                // Scenario 4: Business Failure - Exits via Exclusive Gateway
                LOG.warn("  -> Action: Completing with isPaymentSuccessful=false (Card 5555)");
                client.newCompleteCommand(job.getKey())
                        .variables(Map.of("isPaymentSuccessful", false))
                        .send()
                        .join();
                return;
            }
        }

        // Default: Success
        LOG.info("  -> Action: Completing with isPaymentSuccessful=true (Default Success)");
        client.newCompleteCommand(job.getKey())
                .variables(Map.of("isPaymentSuccessful", true))
                .send()
                .join();
    }

    // Simple workers for notification/support tasks
    @JobWorker(type = "update-balance")
    public void updateBalance() { LOG.info("Worker: Credit Card Balance updated successfully. ✅"); }

    @JobWorker(type = "notify-user-error")
    public void notifyUserError(final ActivatedJob job) {
        LOG.warn("Worker: Notifying user about Invalid Data. Element: {}", job.getElementId());
    }

    @JobWorker(type = "notify-user-rejected")
    public void notifyUserRejected(final ActivatedJob job) {
        LOG.warn("Worker: Notifying user about Rejected Review. Element: {}", job.getElementId());
    }

    @JobWorker(type = "notify-user-gateway-failure")
    public void notifyUserGatewayFailure(final ActivatedJob job) {
        LOG.warn("Worker: Notifying user about Payment Failed (Gateway Business Error). Element: {}", job.getElementId());
    }

    @JobWorker(type = "notify-support")
    public void notifySupport() { LOG.error("Worker: Support notified about Gateway Technical Error. 🚨"); }
}