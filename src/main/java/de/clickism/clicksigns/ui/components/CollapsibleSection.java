package de.clickism.clicksigns.ui.components;

import de.clickism.clickui.State;
import de.clickism.clickui.UiColor;
import de.clickism.clickui.UiComponent;
import de.clickism.clickui.elements.Box;
import de.clickism.clickui.layout.Align;

import java.util.function.Consumer;

/**
 * A minimal collapsible section with a clickable header (containing an inline collapse indicator)
 * and lazily-built body content.
 */
public class CollapsibleSection extends UiComponent<CollapsibleSection> implements CommonComponents {
    private final State<Boolean> collapsed = state(false);
    private final Consumer<Box> header;
    private final Consumer<Box> content;
    private Consumer<Boolean> onToggle = ignored -> {};

    public CollapsibleSection(Consumer<Box> header, Consumer<Box> content) {
        this.header = header;
        this.content = content;
    }

    public CollapsibleSection collapsed(boolean isCollapsed) {
        collapsed.update(isCollapsed);
        return this;
    }

    public CollapsibleSection bind(CollapseState state, String key) {
        collapsed.update(state.isCollapsed(key));
        onToggle = next -> state.setCollapsed(key, next);
        return this;
    }

    @Override
    protected void build() {
        boolean isCollapsed = collapsed.get();
        growWidth().childGap(3);

        var headerBox = box()
            .horizontal()
            .growWidth()
            .crossAlign(Align.CENTER)
            .padding(2, 4)
            .childGap(4)
            .onClick(event -> {
                if (!event.isLeftClick()) return;
                event.consume();
                event.playSound();
                boolean next = !collapsed.get();
                collapsed.update(next);
                onToggle.accept(next);
            })
            .children(
                box()
                    .width(7)
                    .alignCenter()
                    .children(
                        text(isCollapsed ? "→" : "↓")
                            .padding(2, 0, 0, 0)
                            .style(style()
                                .fontScale(0.8f)
                                .textColor(UiColor.LIGHT_GRAY))
                    )
            );
        header.accept(headerBox);
        add(headerBox);

        if (!isCollapsed) {
            var body = box().growWidth();
            content.accept(body);
            add(body);
        }
    }
}
