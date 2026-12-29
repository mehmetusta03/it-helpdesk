package com.ithelpdesk.web;

import org.springframework.context.MessageSource;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/**
 * Exposes {@link UiLabels} to every page as {@code ui}. A controller advice (not a plain bean)
 * so that @WebMvcTest slices, which load advices but not components, render templates too.
 */
@ControllerAdvice
public class UiLabelsAdvice {

    private final UiLabels labels;

    public UiLabelsAdvice(MessageSource messages) {
        this.labels = new UiLabels(messages);
    }

    @ModelAttribute("ui")
    public UiLabels ui() {
        return labels;
    }
}
