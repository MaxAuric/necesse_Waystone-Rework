package waystonerework;

import necesse.engine.registries.RecipeTechRegistry;
import necesse.entity.mobs.PlayerMob;
import necesse.inventory.Inventory;
import necesse.inventory.InventoryRange;
import necesse.inventory.recipe.CanCraft;
import necesse.inventory.recipe.Ingredient;
import necesse.inventory.recipe.Recipe;
import necesse.inventory.recipe.Recipes;
import necesse.inventory.recipe.Tech;
import necesse.level.maps.Level;
import waystonerework.items.NotebookItem;
import waystonerework.objects.GlobalstoneObject;
import waystonerework.objects.ValheimPortalObject;
import waystonerework.world.WaystoneNetworkWorldData;

/**
 * Registers crafting recipes for Waystone Rework while preserving vanilla
 * Mage shop purchases and Elder boss rewards.
 * Valheim Portal and Globalstone recipes respect /portalstyle <valheim|necesse>.
 */
public class WaystoneReworkRecipes {

    private static class StyleGatedRecipe extends Recipe {
        private final String requiredStyle;

        public StyleGatedRecipe(String resultStringID, int resultAmount, Tech tech, Ingredient[] ingredients, String requiredStyle) {
            super(resultStringID, resultAmount, tech, ingredients);
            this.requiredStyle = requiredStyle;
        }

        private boolean isStyleActive(Level level) {
            if (level != null && level.isServer()) {
                WaystoneNetworkWorldData data = WaystoneNetworkWorldData.getData(level);
                if (data != null) {
                    return requiredStyle.equalsIgnoreCase(data.getPortalStyle());
                }
            }
            return requiredStyle.equalsIgnoreCase(WaystoneReworkMod.clientPortalStyle);
        }

        @Override
        public CanCraft canCraft(Level level, PlayerMob player, Inventory inv, boolean countAllIngredients) {
            if (!isStyleActive(level)) {
                return new CanCraft(this, countAllIngredients);
            }
            return super.canCraft(level, player, inv, countAllIngredients);
        }

        @Override
        public CanCraft canCraft(Level level, PlayerMob player, Iterable<Inventory> invList, boolean countAllIngredients) {
            if (!isStyleActive(level)) {
                return new CanCraft(this, countAllIngredients);
            }
            return super.canCraft(level, player, invList, countAllIngredients);
        }

        @Override
        public CanCraft canCraftRange(Level level, PlayerMob player, InventoryRange invRange, boolean countAllIngredients) {
            if (!isStyleActive(level)) {
                return new CanCraft(this, countAllIngredients);
            }
            return super.canCraftRange(level, player, invRange, countAllIngredients);
        }

        @Override
        public CanCraft canCraftRange(Level level, PlayerMob player, Iterable<InventoryRange> invList, boolean countAllIngredients) {
            if (!isStyleActive(level)) {
                return new CanCraft(this, countAllIngredients);
            }
            return super.canCraftRange(level, player, invList, countAllIngredients);
        }
    }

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

        // Valheim-style Runic Portal: 100 Stone + 7 Amethyst at Demonic Workstation (active when /portalstyle valheim)
        Recipes.registerModRecipe(new StyleGatedRecipe(
                ValheimPortalObject.MASTER_ID,
                1,
                RecipeTechRegistry.DEMONIC_WORKSTATION,
                new Ingredient[] {
                        new Ingredient("anystone", 100),
                        new Ingredient("amethyst", 7)
                },
                WaystoneNetworkWorldData.STYLE_VALHEIM
        ).showAfter("homestone"));

        // Necesse-style Globalstone: 100 Stone + 10 Copper + 10 Iron + 10 Gold + 10 Demonic + 30 Quartz (active when /portalstyle necesse)
        Recipes.registerModRecipe(new StyleGatedRecipe(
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
                },
                WaystoneNetworkWorldData.STYLE_NECESSE
        ).showAfter(ValheimPortalObject.MASTER_ID));
    }
}
