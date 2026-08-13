package com.stockflow.controller;

import com.stockflow.service.MessageBundleService;
import io.swagger.v3.oas.annotations.tags.Tag;

import java.util.Locale;
import java.util.Map;
import java.util.Set;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Exposes HTTP endpoints for localization operations.
 */
@RestController
@RequestMapping("/api/v1/i18n")
@Tag(name = "Localization")
public class LocalizationController {
    private static final Set<String> SUPPORTED = Set.of("en", "hy", "ru");
    private final MessageBundleService messages;

    public LocalizationController(MessageBundleService messages) {
        this.messages = messages;
    }

    /**
     * Returns the localized interface message bundle.
     *
     * @param lang requested interface language code
     * @return result produced by the operation
     * @throws Exception if the operation cannot be completed
     */
    @GetMapping("/messages")
    public Map<String, String> messages(@RequestParam(defaultValue = "en") String lang)
            throws Exception {
        String language = SUPPORTED.contains(lang) ? lang : "en";
        return messages.interfaceMessages(Locale.forLanguageTag(language));
    }
}
