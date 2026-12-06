package br.unicamp.mc322.heroquest.item;

import br.unicamp.mc322.heroquest.exception.EquipmentRestrictionException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Encapsulated hero backpack enforcing capacity limits and returning unmodifiable views.
 */
public final class Inventory {

    public static final int MAX_CAPACITY = 12;

    private final List<Item> items = new ArrayList<>();

    public void add(Item item) throws EquipmentRestrictionException {
        Objects.requireNonNull(item, "item must not be null");
        if (items.size() >= MAX_CAPACITY) {
            throw new EquipmentRestrictionException(
                    "Backpack is full (" + MAX_CAPACITY + " items max).");
        }
        items.add(item);
    }

    public boolean remove(Item item) {
        return items.remove(item);
    }

    public boolean contains(Item item) {
        return items.contains(item);
    }

    public int size() {
        return items.size();
    }

    public boolean isFull() {
        return items.size() >= MAX_CAPACITY;
    }

    public List<Item> getItems() {
        return Collections.unmodifiableList(items);
    }

    public List<Weapon> getWeapons() {
        return items.stream()
                .filter(Weapon.class::isInstance)
                .map(Weapon.class::cast)
                .toList();
    }

    public List<Armor> getArmors() {
        return items.stream()
                .filter(Armor.class::isInstance)
                .map(Armor.class::cast)
                .toList();
    }

    public List<ConsumableItem> getConsumables() {
        return items.stream()
                .filter(ConsumableItem.class::isInstance)
                .map(ConsumableItem.class::cast)
                .toList();
    }

    public <T extends Item> Optional<T> findFirst(Class<T> type) {
        Objects.requireNonNull(type, "type must not be null");
        return items.stream().filter(type::isInstance).map(type::cast).findFirst();
    }
}
