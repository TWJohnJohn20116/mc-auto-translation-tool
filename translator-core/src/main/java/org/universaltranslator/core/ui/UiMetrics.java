package org.universaltranslator.core.ui;

/** Text measurement, kept apart from drawing because input handling needs it outside a frame. */
public interface UiMetrics {
    int width(String value);
}
