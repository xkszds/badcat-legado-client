package app.badcat.engine;

import java.util.AbstractList;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Java-facing, read-only List wrapper matching the public collection methods
 * available from Legado's Java/Jsoup Elements API.
 */
public final class LegadoSourceElementList extends AbstractList<LegadoSourceElement> {
    private final List<LegadoSourceElement> items;

    public LegadoSourceElementList(List<LegadoSourceElement> items) {
        this.items = new ArrayList<>(Objects.requireNonNull(items, "items"));
    }

    @Override
    public LegadoSourceElement get(int index) {
        return items.get(index);
    }

    @Override
    public int size() {
        return items.size();
    }

    public LegadoSourceElement first() {
        return items.isEmpty() ? null : items.get(0);
    }

    public LegadoSourceElement last() {
        return items.isEmpty() ? null : items.get(items.size() - 1);
    }

    public int getLength() {
        return size();
    }
}
