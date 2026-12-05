package waystonerework;

import necesse.engine.registries.RecipeTechRegistry;
import necesse.inventory.recipe.Ingredient;
import necesse.inventory.recipe.Recipe;
import necesse.inventory.recipe.Recipes;
import waystonerework.items.NotebookItem;
import waystonerework.objects.GlobalstoneObject;
import waystonerework.objects.ValheimPortalObject;

/**
 * Registers crafting recipes for Waystone Rework while preserving vanilla
 * Mage shop purchases and Elder boss rewards.
 * Players can freely craft and use both Valheim Portals and Necesse Globalstones.
 */
public class WaystoneReworkRecipes {

    public static void registerRecipes() {
        // Notebook (basic Workstation): 1 base Book
        Recipes.registerModRecipe(new Recipe(
                NotebookItem.ITEM_ID,
                1,
                RecipeTechRegistry.WORKSTATION,
                new Ingredient[] {
                        new Ingredient("book", 1)
                }
        ));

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

        // Valheim-style Runic Portal: 100 Stone + 7 Amethyst at Demonic Workstation
        Recipes.registerModRecipe(new Recipe(
                ValheimPortalObject.MASTER_ID,
                1,
                RecipeTechRegistry.DEMONIC_WORKSTATION,
                new Ingredient[] {
                        new Ingredient("anystone", 100),
                        new Ingredient("amethyst", 7)
                }
        ).showAfter("homestone"));

        // Necesse-style Globalstone: 100 Stone + 10 Copper + 10 Iron + 10 Gold + 10 Demonic + 30 Quartz
        Recipes.registerModRecipe(new Recipe(
                GlobalstoneObject.MASTER_ID,
                1,
                RecipeTechRegistry.DEMONIC_WORKSTATION,
                new Ingredient[] {
                        new Ingredient("anystone", 100),
                        new Ingredient("copperbar", 10),
                        new Ingredient("ironbar", 10),
                        new Ingredient("goldbar", 10),
                        new Ingredient("demonicbar", 10),
                        new Ingredient("quartz", 30)
                }
        ).showAfter(ValheimPortalObject.MASTER_ID));
    }
}
