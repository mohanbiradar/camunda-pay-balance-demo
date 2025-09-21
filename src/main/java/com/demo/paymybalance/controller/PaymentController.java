package com.demo.paymybalance.controller;

import io.camunda.zeebe.client.ZeebeClient;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/payment")
public class PaymentController {

    private final ZeebeClient zeebeClient;

    public PaymentController(ZeebeClient zeebeClient) {
        this.zeebeClient = zeebeClient;
    }

    // Example JSON body: {"amount": 500.00, "cardNumber": "1234567890123456", "ccId": "CC-9988"}
    @PostMapping("/start")
    public String startPaymentProcess(@RequestBody Map<String, Object> paymentVariables) {
        // Ensure amount is a Double for variable comparison in BPMN
        if (paymentVariables.containsKey("amount") && paymentVariables.get("amount") instanceof Integer) {
            paymentVariables.put("amount", ((Integer) paymentVariables.get("amount")).doubleValue());
        }

        zeebeClient.newCreateInstanceCommand()
                .bpmnProcessId("CreditCardPaymentProcess")
                .latestVersion()
                .variables(paymentVariables)
                .send()
                .join();

        return "Process instance started for CC-ID: " + paymentVariables.get("ccId")
                + ". Check Camunda Operate/Tasklist for progress.";
    }

    @GetMapping("/health")
    public ResponseEntity<?> healthCheck() {
        Map<String, Object> response = new HashMap<>();
        response.put("status", "UP");
        response.put("service", "Pay Balance Demo");
        response.put("timestamp", System.currentTimeMillis());
        return ResponseEntity.ok(response);
    }
}