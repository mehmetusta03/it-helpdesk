package com.ithelpdesk.web;

import com.ithelpdesk.model.*;
import org.junit.jupiter.api.Test;
import org.springframework.context.support.ResourceBundleMessageSource;

import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

class UiLabelsTest {

    private final UiLabels labels = new UiLabels(messageSource());

    private static ResourceBundleMessageSource messageSource() {
        ResourceBundleMessageSource source = new ResourceBundleMessageSource();
        source.setBasename("messages");
        source.setDefaultEncoding("UTF-8");
        source.setFallbackToSystemLocale(false);
        return source;
    }

    @Test
    void translatesEnumsToTurkish() {
        assertThat(labels.label(Priority.CRITICAL)).isEqualTo("Kritik");
        assertThat(labels.label(RequestStatus.IN_PROGRESS)).isEqualTo("Devam Ediyor");
        assertThat(labels.label(SlaStatus.AT_RISK)).isEqualTo("Risk Altında");
        assertThat(labels.label(Role.MANAGER)).isEqualTo("Yönetici");
        assertThat(labels.label((Enum<?>) null)).isEmpty();
    }

    @Test
    void everyDisplayedEnumConstantHasALabel() {
        List<Class<? extends Enum<?>>> types = List.of(Priority.class, RequestStatus.class, SlaStatus.class,
                RequestCategory.class, Role.class, NotificationType.class, AuditAction.class);
        for (Class<? extends Enum<?>> type : types) {
            Stream.of(type.getEnumConstants()).forEach(constant ->
                    assertThat(labels.label(constant)).as(type.getSimpleName() + "." + constant.name())
                            .isNotEqualTo(constant.name()));
        }
    }

    @Test
    void translatesStoredTextAndKeepsUnknownText() {
        assertThat(labels.label("REOPENED", RequestStatus.class)).isEqualTo("Yeniden Açıldı");
        assertThat(labels.label("Elif Demir", RequestStatus.class)).isEqualTo("Elif Demir");
        assertThat(labels.label(null, RequestStatus.class)).isEqualTo("-");
    }

    @Test
    void translatesAuditValues() {
        assertThat(labels.value("IN_PROGRESS")).isEqualTo("Devam Ediyor");
        assertThat(labels.value("CRITICAL")).isEqualTo("Kritik");
        assertThat(labels.value("BREACHED")).isEqualTo("Süresi Aşıldı");
        assertThat(labels.value("EMPLOYEE")).isEqualTo("Çalışan");
        assertThat(labels.value("INTERNAL_NOTE")).isEqualTo("Dahili not");
        assertThat(labels.value("COMMENT")).isEqualTo("Yorum");
        assertThat(labels.value("none")).isEqualTo("-");
        assertThat(labels.value("Elif Demir")).isEqualTo("Elif Demir");
        assertThat(labels.value(null)).isEqualTo("-");
    }

    @Test
    void defaultsReadTheBundledMessages() {
        assertThat(UiLabels.defaults().label(RequestStatus.REOPENED)).isEqualTo("Yeniden Açıldı");
        assertThat(UiLabels.defaults().label(Priority.LOW)).isEqualTo("Düşük");
    }
}
