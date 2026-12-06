package br.unicamp.mc322.heroquest.exception;

/**
 * Thrown when a hero attempts to equip class-restricted gear or exceed inventory capacity.
 */
public class EquipmentRestrictionException extends GameRuleException {

    public EquipmentRestrictionException(String message) {
        super(message);
    }
}
