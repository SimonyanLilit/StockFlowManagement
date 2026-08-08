package com.stockflow.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.support.ResourceBundleMessageSource;
import org.springframework.core.io.DefaultResourceLoader;

import java.util.Locale;

import static org.assertj.core.api.Assertions.assertThat;

class MessageBundleServiceTests {
    private MessageBundleService service;

    @BeforeEach
    void setUp() throws Exception {
        ResourceBundleMessageSource source = new ResourceBundleMessageSource();
        source.setBasename("messages");
        source.setDefaultEncoding("UTF-8");
        source.setFallbackToSystemLocale(false);
        service = new MessageBundleService(source, new DefaultResourceLoader());
        service.loadBaseBundle();
    }

    @Test
    void exposesCompleteTranslatedInterfaceBundles() {
        var english = service.interfaceMessages(Locale.ENGLISH);
        var armenian = service.interfaceMessages(Locale.forLanguageTag("hy"));
        var russian = service.interfaceMessages(Locale.forLanguageTag("ru"));

        assertThat(english).hasSameSizeAs(armenian).hasSameSizeAs(russian).hasSizeGreaterThan(200);
        assertThat(armenian).containsEntry("Inventory", "Պաշարներ");
        assertThat(russian).containsEntry("Inventory", "Запасы");
        assertThat(armenian.keySet()).containsExactlyInAnyOrderElementsOf(english.keySet());
        assertThat(russian.keySet()).containsExactlyInAnyOrderElementsOf(english.keySet());
    }

    @Test
    void translatesApiErrorsFromTheSameBundles() {
        assertThat(service.translate("User not found", Locale.forLanguageTag("hy")))
                .isEqualTo("Օգտատերը չի գտնվել");
        assertThat(service.translate("User not found", Locale.forLanguageTag("ru")))
                .isEqualTo("Пользователь не найден");
    }
}
