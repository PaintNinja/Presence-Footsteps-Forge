package com.minelittlepony.common.client.gui;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import com.google.common.base.Splitter;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.narration.NarrationSupplier;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;

public interface Tooltip extends NarrationSupplier {
    Splitter LINE_SPLITTER = Splitter.onPattern("\r?\n|\\\\n");

    List<Component> getLines();

    @Override
    default void updateNarration(NarrationElementOutput narrationMsg) {
        getLines().forEach(line -> narrationMsg.add(NarratedElementType.HINT, line));
    }

    default CharSequence getString() {
        StringBuilder builder = new StringBuilder();
        getLines().forEach(line -> {
            if (builder.length() > 0) {
                builder.append('\n');
            }
            builder.append(line.getString());
        });
        return builder;
    }

    default Stream<Component> stream() {
        return getLines().stream();
    }

    default net.minecraft.client.gui.components.Tooltip toTooltip() {
        var tooltip = net.minecraft.client.gui.components.Tooltip.create(Component.empty());
        tooltip.cachedTooltip = stream().map(Component::getVisualOrderText).toList();
        return tooltip;
    }

    static Tooltip of(List<Component> lines) {
        List<Component> flines = lines.stream()
                .map(Tooltip::of)
                .flatMap(Tooltip::stream)
                .collect(Collectors.toList());
        return () -> flines;
    }

    static Tooltip of(List<FormattedText> lines, Style style) {
        List<Component> flines = lines.stream()
                .map(line -> of(line, style))
                .flatMap(Tooltip::stream)
                .collect(Collectors.toList());
        return () -> flines;
    }

    static Tooltip of(String text) {
        return of(Component.translatable(text));
    }

    static Tooltip of(Component text) {
        return of(text, text.getStyle());
    }

    static Tooltip of(FormattedText text, Style styl) {
        List<Component> lines = new ArrayList<>();
        lines.add(Component.empty());

        text.visit((style, part) -> {
            List<Component> parts = LINE_SPLITTER.splitToList(part)
                    .stream()
                    .map(i -> Component.literal(i).withStyle(style))
                    .collect(Collectors.toList());

            lines.add(((MutableComponent)lines.remove(lines.size() - 1)).append(parts.remove(0)));
            lines.addAll(parts);

            return Optional.empty();
        }, styl);

        return () -> lines;
    }

    static Tooltip of(String text, int maxWidth) {
        return of(Component.translatable(text), maxWidth);
    }

    static Tooltip of(Component text, int maxWidth) {
        return of(text, text.getStyle(), maxWidth);
    }

    static Tooltip of(FormattedText text, Style style, int maxWidth) {
        return of(Minecraft.getInstance().font.getSplitter().splitLines(text, maxWidth, style), style);
    }
}
