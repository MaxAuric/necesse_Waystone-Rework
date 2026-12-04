package waystonerework.patches;

import necesse.engine.modLoader.annotations.ModMethodPatch;
import necesse.inventory.lootTable.LootTable;
import necesse.inventory.lootTable.lootItem.LootItem;
import necesse.level.gameObject.WaystoneObject;
import necesse.level.maps.Level;
import net.bytebuddy.asm.Advice;

/**
 * Makes Waystones drop their item when mined instead of being destroyed.
 */
@ModMethodPatch(target = WaystoneObject.class, name = "getLootTable", arguments = {Level.class, int.class, int.class, int.class})
public class WaystoneLootPatch {

    @Advice.OnMethodExit
    static void onExit(@Advice.Return(readOnly = false) LootTable lootTable) {
        lootTable = new LootTable(new LootItem("waystone"));
    }
}
