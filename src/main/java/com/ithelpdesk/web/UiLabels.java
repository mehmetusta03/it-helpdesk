package com.ithelpdesk.web;

import com.ithelpdesk.model.Priority;
import com.ithelpdesk.model.RequestStatus;
import com.ithelpdesk.model.Role;
import com.ithelpdesk.model.SlaStatus;
import org.springframework.context.MessageSource;
import org.springframework.context.support.ResourceBundleMessageSource;

import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Turkish display labels for enums, read from messages.properties.
 * Templates call {@code ${ui.label(req.priority)}} (model attribute from {@link UiLabelsAdvice});
 * values sent by forms stay the enum names.
 */
public class UiLabels {

    private static final Locale TURKISH = Locale.forLanguageTag("tr-TR");

    private final MessageSource messages;

    public UiLabels(MessageSource messages) {
        this.messages = messages;
    }

    private static final UiLabels DEFAULTS = new UiLabels(bundledMessages());

    /**
     * Labels read straight from messages.properties, for code outside a request such as
     * the notification texts written by NotificationService.
     */
    public static UiLabels defaults() {
        return DEFAULTS;
    }

    private static MessageSource bundledMessages() {
        ResourceBundleMessageSource source = new ResourceBundleMessageSource();
        source.setBasename("messages");
        source.setDefaultEncoding("UTF-8");
        source.setFallbackToSystemLocale(false);
        return source;
    }

    /** Label for an enum constant, or its name if no label is defined; empty for null. */
    public String label(Enum<?> value) {
        if (value == null) {
            return "";
        }
        String key = "enum." + value.getDeclaringClass().getSimpleName() + "." + value.name();
        return messages.getMessage(key, null, value.name(), TURKISH);
    }

    /**
     * Label for a value stored as text, such as an audit log's old/new status ("IN_PROGRESS").
     * Falls back to the text itself when it is not a constant of the given enum.
     */
    public String label(String text, Class<? extends Enum<?>> type) {
        if (text == null || text.isBlank()) {
            return "-";
        }
        for (Enum<?> constant : type.getEnumConstants()) {
            if (constant.name().equals(text)) {
                return label(constant);
            }
        }
        return text;
    }

    /**
     * Label for an audit log's old/new value. These hold a status, priority, SLA status or role, or free text
     * such as a technician's name, which is returned unchanged.
     */
    public String value(String text) {
        if (text == null || text.isBlank()) {
            return "-";
        }
        String token = AUDIT_TOKENS.get(text);
        if (token != null) {
            return token;
        }
        for (Class<? extends Enum<?>> type : AUDIT_TYPES) {
            String label = label(text, type);
            if (!label.equals(text)) {
                return label;
            }
        }
        return text;
    }

    private static final List<Class<? extends Enum<?>>> AUDIT_TYPES =
            List.of(RequestStatus.class, Priority.class, SlaStatus.class, Role.class);

    /** Fixed codes written by CommentService and ServiceRequestService into audit values. */
    private static final Map<String, String> AUDIT_TOKENS = Map.of(
            "COMMENT", "Yorum",
            "INTERNAL_NOTE", "Dahili not",
            "none", "-");
}
