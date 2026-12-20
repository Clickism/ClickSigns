package de.clickism.clicksigns.ui.screen.texture;

import de.clickism.clicksigns.sign.texture.source.TextureProcessor;
import de.clickism.clicksigns.sign.texture.source.TextureSource;
import de.clickism.clicksigns.ui.editable.Editable;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Nullable;

import java.util.*;
import java.util.function.UnaryOperator;
import java.util.stream.Collectors;

public class EditableTextureSource {
    private final Map<UUID, Editable<TextureProcessor>> processorMap = new HashMap<>();
    private final List<Editable<TextureProcessor>> processors;
    private final List<Runnable> onChangeListeners = new ArrayList<>();
    private Identifier base;
    private @Nullable Identifier parentId;

    public EditableTextureSource(TextureSource textureSource) {
        this.base = textureSource.base();
        this.parentId = textureSource.parentId();
        this.processors = textureSource.processors().stream()
            .map(Editable::createRandom)
            .collect(Collectors.toCollection(ArrayList::new));
        this.processors.forEach(p ->
            this.processorMap.put(p.id(), p));
    }

    public EditableTextureSource onTextureSourceChanged(Runnable listener) {
        this.onChangeListeners.add(listener);
        return this;
    }

    private void notifyListeners() {
        for (Runnable listener : onChangeListeners) {
            listener.run();
        }
    }

    public Identifier base() {
        return base;
    }

    public @Nullable Identifier parentId() {
        return parentId;
    }

    public void base(Identifier base) {
        base(base, null);
    }

    public void base(Identifier base, @Nullable Identifier parentId) {
        this.base = base;
        this.parentId = parentId;
        notifyListeners();
    }

    /**
     * Returns a TextureSource that represents the state of the texture before the specified processor has been applied.
     * (And all processors before it)
     * @param processorId the UUID of the processor before which to build the TextureSource
     * @return a TextureSource representing the state before the specified processor
     */
    public TextureSource beforeProcessor(UUID processorId) {
        List<TextureProcessor> processors = new ArrayList<>();
        for (var editable : this.processors) {
            if (editable.id().equals(processorId)) {
                break;
            }
            processors.add(editable.current());
        }
        return new TextureSource(base, processors, parentId);
    }

    /**
     * Returns a TextureSource that represents the state of the texture after the specified processor has been applied.
     * (And all processors before it)
     * @param processorId the UUID of the processor after which to build the TextureSource
     * @return a TextureSource representing the state after the specified processor
     */
    public TextureSource afterProcessor(UUID processorId) {
        List<TextureProcessor> processors = new ArrayList<>();
        for (var editable : this.processors) {
            processors.add(editable.current());
            if (editable.id().equals(processorId)) {
                break;
            }
        }
        return new TextureSource(base, processors, parentId);
    }

    public List<Editable<TextureProcessor>> processors() {
        return Collections.unmodifiableList(processors);
    }

    public Editable<TextureProcessor> processor(UUID id) {
        return this.processorMap.get(id);
    }

    public void addProcessor(TextureProcessor processor) {
        var editable = Editable.createRandom(processor);
        this.processors.add(editable);
        this.processorMap.put(editable.id(), editable);
        notifyListeners();
    }

    public void removeProcessor(Editable<TextureProcessor> processor) {
        this.processors.remove(processor);
        this.processorMap.remove(processor.id());
        notifyListeners();
    }

    public void updateProcessor(UUID id, UnaryOperator<TextureProcessor> updater) {
        var editable = this.processorMap.get(id);
        editable.update(updater);
        notifyListeners();
    }

    public void moveProcessor(UUID id, int indexDelta) {
        var editable = this.processorMap.get(id);
        int currentIndex = this.processors.indexOf(editable);
        int newIndex = currentIndex + indexDelta;
        if (newIndex < 0 || newIndex >= this.processors.size()) {
            return; // Out of bounds, do nothing
        }
        Collections.swap(this.processors, currentIndex, newIndex);
        notifyListeners();
    }

    public TextureSource build() {
        return new TextureSource(base, processors.stream()
            .map(Editable::current)
            .toList(), parentId);
    }
}
