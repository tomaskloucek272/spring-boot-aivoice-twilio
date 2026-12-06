package com.example.demo.call;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

@Service
public class OutboundCallService {

    private final ElevenLabsProperties props;
    private final RestClient restClient;

    public OutboundCallService(ElevenLabsProperties props) {
        this.props = props;
        this.restClient = RestClient.builder()
                .baseUrl(props.baseUrl())
                .defaultHeader("xi-api-key", props.apiKey())
                .build();
    }

    /** Returns the raw ElevenLabs response (success, message, conversation_id, callSid). */
    public Map<String, Object> startCall(OutboundCallRequest request) {
        Map<String, Object> clientData = new LinkedHashMap<>();
        if (request.dynamicVariables() != null && !request.dynamicVariables().isEmpty()) {
            clientData.put("dynamic_variables", request.dynamicVariables());
        }
        if (request.language() != null && !request.language().isBlank()) {
            clientData.put("conversation_config_override",
                    Map.of("agent", Map.of("language", request.language())));
        }

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("agent_id", props.agentId());
        body.put("agent_phone_number_id", props.agentPhoneNumberId());
        body.put("to_number", request.toNumber());
        if (!clientData.isEmpty()) {
            body.put("conversation_initiation_client_data", clientData);
        }

        return restClient.post()
                .uri("/v1/convai/twilio/outbound-call")
                .body(body)
                .retrieve()
                .body(new org.springframework.core.ParameterizedTypeReference<>() {
                });
    }
}
