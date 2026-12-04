package yagen.waitmydawn.yagens_mobs.entity.coralfish;

/** Per-serving values. Balance each recipe against its full output stack. */
enum DishNutrition {
    KELP_FISH_ROLL(7, 6.5F),
    TIDAL_FISH_SOUP(14, 14F),
    SURF_AND_SAND_SKEWER(12, 11F),
    CORAL_FISH_SANDWICH(16, 14.5F),
    DESERT_SKATE_TOMATO_RICE(11, 7F);

    final int hunger;
    final float saturation;

    DishNutrition(int hunger, float saturation) {
        this.hunger = hunger;
        this.saturation = saturation;
    }

    float saturationModifier() {
        return saturation / (2 * hunger);
    }
}
