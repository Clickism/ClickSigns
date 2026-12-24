package de.clickism.clicksigns.ui.components;

import de.clickism.clickui.Ref;
import de.clickism.clickui.State;
import de.clickism.clickui.UiColor;
import de.clickism.clickui.UiComponent;
import de.clickism.clickui.elements.input.TextField;
import de.clickism.clickui.layout.Align;
import net.minecraft.network.chat.Component;

import java.util.function.Consumer;

import static de.clickism.clicksigns.util.ComponentUtil.t;

/**
 * Search bar component containing a text field and a clear button when non-empty.
 */
public class SearchBar extends UiComponent<SearchBar> implements CommonComponents {
    private static final int DEFAULT_MAX_LENGTH = 64;

    private final State<String> query = state("");
    private final Ref<TextField> fieldRef = Ref.nullable();

    private String placeholder = t("clicksigns.ui.search").getString();
    private int maxLength = DEFAULT_MAX_LENGTH;
    private Consumer<String> onQueryChanged = query -> {};

    /**
     * Returns the current search query.
     *
     * @return the current query string
     */
    public String query() {
        return query.get();
    }

    /**
     * Sets the current search query without firing {@link #onQueryChanged(Consumer)}.
     *
     * @param query the new query string
     * @return this SearchBar for method chaining
     */
    public SearchBar query(String query) {
        var value = query == null ? "" : query;
        var field = fieldRef.get();
        if (field != null) {
            field.value(value);
        }
        this.query.update(value);
        return this;
    }

    /**
     * Sets the placeholder text displayed when the search bar is empty.
     *
     * @param placeholder the placeholder component
     * @return this SearchBar for method chaining
     */
    public SearchBar placeholder(Component placeholder) {
        return placeholder(placeholder.getString());
    }

    /**
     * Sets the placeholder text displayed when the search bar is empty.
     *
     * @param placeholder the placeholder string
     * @return this SearchBar for method chaining
     */
    public SearchBar placeholder(String placeholder) {
        this.placeholder = placeholder == null ? "" : placeholder;
        this.invalidateTree();
        return this;
    }

    /**
     * Sets the maximum number of characters allowed in the search field.
     *
     * @param maxLength the maximum length
     * @return this SearchBar for method chaining
     */
    public SearchBar maxLength(int maxLength) {
        this.maxLength = maxLength;
        this.invalidateTree();
        return this;
    }

    /**
     * Sets a listener that is invoked whenever the search query changes.
     *
     * @param onQueryChanged the listener to call on query changes
     * @return this SearchBar for method chaining
     */
    public SearchBar onQueryChanged(Consumer<String> onQueryChanged) {
        this.onQueryChanged = onQueryChanged;
        return this;
    }

    /**
     * Clears the search query and notifies {@link #onQueryChanged(Consumer)} if it was non-empty.
     *
     * @return this SearchBar for method chaining
     */
    public SearchBar clearQuery() {
        if (query.get().isEmpty()) {
            return this;
        }
        var field = fieldRef.get();
        if (field != null) {
            field.value("");
        }
        query.update("");
        onQueryChanged.accept("");
        return this;
    }

    @Override
    protected void build() {
        var field = memo("field", () -> textField()
            .value(query.get())
            .maxLength(maxLength)
            .onValueChanged(value -> {
                query.update(value);
                onQueryChanged.accept(value);
            })
            .ref(fieldRef)
            .growWidth());
        field.placeholder(placeholder)
            .maxLength(maxLength);

        this.horizontal()
            .growWidth()
            .childGap(4)
            .crossAlign(Align.CENTER)
            .children(
                field,
                !query.get().isEmpty()
                    ? button("✕")
                        .width(18)
                        .buttonColor(UiColor.GRAY)
                        .onClick(event -> clearQuery())
                    : null
            );
    }
}
