package com.example.demo.call;

import java.util.Map;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/**
 * Request to start an outbound call.
 *
 * @param toNumber         callee number in E.164 format, e.g. +420123456789
 * @param language         optional agent language override, e.g. "en"
 * @param dynamicVariables optional variables available in the agent prompt (full_name, city, ...)
 */
public record OutboundCallRequest(
        @NotBlank @Pattern(regexp = "^\\+[1-9]\\d{6,14}$", message = "must be in E.164 format") String toNumber,
        String language,
        Map<String, String> dynamicVariables) {
}
