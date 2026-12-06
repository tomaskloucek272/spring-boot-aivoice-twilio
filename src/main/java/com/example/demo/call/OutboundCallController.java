package com.example.demo.call;

import java.util.Map;

import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestClientResponseException;

@RestController
public class OutboundCallController {

    private final OutboundCallService service;

    public OutboundCallController(OutboundCallService service) {
        this.service = service;
    }

    @PostMapping("/calls")
    public ResponseEntity<Map<String, Object>> startCall(@Valid @RequestBody OutboundCallRequest request) {
        return ResponseEntity.ok(service.startCall(request));
    }

    @org.springframework.web.bind.annotation.ExceptionHandler(RestClientResponseException.class)
    ResponseEntity<String> handleUpstream(RestClientResponseException e) {
        return ResponseEntity.status(502).body("ElevenLabs error " + e.getStatusCode() + ": " + e.getResponseBodyAsString());
    }
}
