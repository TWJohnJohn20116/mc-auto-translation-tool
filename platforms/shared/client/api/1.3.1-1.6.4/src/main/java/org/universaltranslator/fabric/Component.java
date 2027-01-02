package org.universaltranslator.fabric;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Stands in for the type of the same name from Minecraft 1.7.2 on: a text with a style and the texts behind it.
 *
 * <p>Before, the game draws and keeps nothing but strings with formatting codes.
 */
public final class Component implements Iterable<Component> {
    private final String contents;
    private final List<Component> siblings = new ArrayList<Component>();
    private Style style = new Style();

    Component(String contents) {
        this.contents = contents;
    }

    public String getContents() {
        return contents;
    }

    public Style getStyle() {
        return style;
    }

    public Component setStyle(Style style) {
        this.style = style;
        return this;
    }

    public Component append(Component text) {
        siblings.add(text);
        return this;
    }

    public List<Component> getSiblings() {
        return siblings;
    }

    /** All of the text without its styles. */
    public String getString() {
        StringBuilder text = new StringBuilder(contents);
        for (Component sibling : siblings) {
            text.append(sibling.getString());
        }
        return text.toString();
    }

    /** This text and everything in it, each with what its style takes over from the texts around it. */
    @Override
    public Iterator<Component> iterator() {
        List<Component> parts = new ArrayList<Component>();
        collect(new Style(), parts);
        return parts.iterator();
    }

    private void collect(Style around, List<Component> parts) {
        Style full = style.over(around);
        parts.add(new Component(contents).setStyle(full));
        for (Component sibling : siblings) {
            sibling.collect(full, parts);
        }
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof Component && contents.equals(((Component) other).contents)
                && style.equals(((Component) other).style) && siblings.equals(((Component) other).siblings);
    }

    @Override
    public int hashCode() {
        return (contents.hashCode() * 31 + style.hashCode()) * 31 + siblings.hashCode();
    }

    /** What a text has to be where it is put into another one. */
    @Override
    public String toString() {
        return getString();
    }
}
