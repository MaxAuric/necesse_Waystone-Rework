package waystonerework;

import necesse.engine.registries.RecipeTechRegistry;
import necesse.inventory.recipe.Ingredient;
import necesse.inventory.recipe.Recipe;
import necesse.inventory.recipe.Recipes;

/**
 * Registers crafting recipes for Waystone Rework while preserving vanilla
 * Mage shop purchases and Elder boss rewards.
 */
public class WaystoneReworkRecipes {

    public static void registerRecipes() {
        // Waystone (local teleport): 25 Stone + 5 Iron Bars + 2 Gold Bars at Demonic Workstation
        Recipes.registerModRecipe(new Recipe(
                "waystone",
                1,
                RecipeTechRegistry.DEMONIC_WORKSTATION,
                new Ingredient[] {
                        new Ingredient("anystone", 25),
                        new Ingredient("ironbar", 5),
                        new Ingredient("goldbar", 2)
                }
        ));

        // Homestone (inter-settlement teleport): 50 Stone + 10 Iron Bars + 5 Gold Bars at Demonic Workstation
        Recipes.registerModRecipe(new Recipe(
                "homestone",
                1,
                RecipeTechRegistry.DEMONIC_WORKSTATION,
                new Ingredient[] {
                        new Ingredient("anystone", 50),
                        new Ingredient("ironbar", 10),
                        new Ingredient("goldbar", 5)
                }
        ).showAfter("waystone"));
    }
}
