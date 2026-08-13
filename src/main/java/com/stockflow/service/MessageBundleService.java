package com.stockflow.service;

import jakarta.annotation.PostConstruct;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;

import org.springframework.context.MessageSource;
import org.springframework.core.io.ResourceLoader;
import org.springframework.stereotype.Service;

/**
 * Coordinates message bundle business operations and transactional rules.
 */
@Service
public class MessageBundleService {
    private final MessageSource messages;
    private final ResourceLoader resources;
    private final Map<String, String> keysByEnglishMessage = new LinkedHashMap<>();

    public MessageBundleService(MessageSource messages, ResourceLoader resources) {
        this.messages = messages;
        this.resources = resources;
    }

    @PostConstruct
    void loadBaseBundle() throws Exception {
        Properties base = new Properties();
        try (var reader =
                     new InputStreamReader(
                             resources.getResource("classpath:messages.properties").getInputStream(),
                             StandardCharsets.UTF_8)) {
            base.load(reader);
        }
        base.stringPropertyNames().stream()
                .sorted()
                .forEach(key -> keysByEnglishMessage.put(base.getProperty(key), key));
    }

    /**
     * Builds the localized interface message bundle.
     *
     * @param locale locale used to resolve translated messages
     * @return result produced by the operation
     */
    public Map<String, String> interfaceMessages(Locale locale) {
        Map<String, String> result = new LinkedHashMap<>();
        keysByEnglishMessage.forEach(
                (english, key) -> {
                    if (key.startsWith("ui.")) result.put(english, messages.getMessage(key, null, locale));
                });
        return result;
    }

    /**
     * Translates a known English application message for the requested locale.
     *
     * @param english english used by the operation
     * @param locale  locale used to resolve translated messages
     * @return result produced by the operation
     */
    public String translate(String english, Locale locale) {
        String key = keysByEnglishMessage.get(english);
        return key == null ? english : messages.getMessage(key, null, locale);
    }
}
