package br.unicamp.mc322.heroquest.item;

/**
 * Common contract for all carried, equipped, looted, or purchased items.
 */
public interface Item {

    String getName();

    String getDescription();

    int getGoldValue();
}
