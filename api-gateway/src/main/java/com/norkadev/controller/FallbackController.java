package com.norkadev.controller;

import java.util.Map;

import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import reactor.core.publisher.Mono;

@RestController
public class FallbackController {

    @RequestMapping("/contactSupport")
    public Mono<Map<String, String>> contactSupport() {
        return Mono.just(Map.of(
                "status", "SERVICE UNAVAILABLE",
                "message", "Order service is temporarily unavailable"));
    }
}
