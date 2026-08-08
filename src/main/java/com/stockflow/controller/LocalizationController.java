package com.stockflow.controller;

import com.stockflow.service.MessageBundleService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Locale;
import java.util.Map;
import java.util.Set;

@RestController
@RequestMapping("/api/v1/i18n")
public class LocalizationController {
    private static final Set<String> SUPPORTED = Set.of("en", "hy", "ru");
    private final MessageBundleService messages;

    public LocalizationController(MessageBundleService messages) {
        this.messages = messages;
    }

    @GetMapping("/messages")
    public Map<String, String> messages(@RequestParam(defaultValue = "en") String lang) throws Exception {
        String language = SUPPORTED.contains(lang) ? lang : "en";
        return messages.interfaceMessages(Locale.forLanguageTag(language));
    }
}
