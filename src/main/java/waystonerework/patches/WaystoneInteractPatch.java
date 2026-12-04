package waystonerework.patches;

import necesse.engine.localization.message.LocalMessage;
import necesse.engine.modLoader.annotations.ModMethodPatch;
import necesse.engine.network.Packet;
import necesse.engine.network.packet.PacketOpenContainer;
import necesse.engine.network.server.ServerClient;
import necesse.engine.registries.ContainerRegistry;
import necesse.engine.world.worldData.SettlementsWorldData;
import necesse.entity.mobs.PlayerMob;
import necesse.entity.objectEntity.WaystoneObjectEntity;
import necesse.level.gameObject.WaystoneObject;
import necesse.level.maps.Level;
import necesse.level.maps.levelData.settlementData.ServerSettlementData;
import net.bytebuddy.asm.Advice;
import waystonerework.WaystoneReworkMod;
import waystonerework.containers.WaystoneMenuContainer;

/**
 * Intercepts WaystoneObject.interact so right-clicking a Waystone opens our
 * local mini-menu (Homestone first + other local Waystones below).
 */
@ModMethodPatch(
        target = WaystoneObject.class,
        name = "interact",
        arguments = {Level.class, int.class, int.class, PlayerMob.class}
)
public class WaystoneInteractPatch {

    @Advice.OnMethodEnter(skipOn = Advice.OnNonDefaultValue.class)
    static boolean onEnter(
            @Advice.Argument(0) Level level,
            @Advice.Argument(1) int tileX,
            @Advice.Argument(2) int tileY,
            @Advice.Argument(3) PlayerMob player
    ) {
        return openWaystoneMenu(level, tileX, tileY, player);
    }

    public static boolean openWaystoneMenu(Level level, int tileX, int tileY, PlayerMob player) {
        if (level == null || !level.isServer()) {
            return true;
        }
        if (player == null || !player.isServerClient()) {
            return true;
        }
        ServerClient client = player.getServerClient();
        WaystoneObjectEntity oe = level.entityManager.getObjectEntity(tileX, tileY, WaystoneObjectEntity.class);
        if (oe == null || oe.settlementUniqueID == 0) {
            client.sendChatMessage(new LocalMessage("ui", "waystoneinvalidhome"));
            return true;
        }
        SettlementsWorldData settlementsData = SettlementsWorldData.getSettlementsData(level);
        ServerSettlementData settlement = settlementsData != null
                ? settlementsData.getOrLoadServerData(oe.settlementUniqueID)
                : null;
        if (settlement == null) {
            client.sendChatMessage(new LocalMessage("ui", "waystoneinvalidhome"));
            return true;
        }

        Packet content = WaystoneMenuContainer.getContainerContent(settlement, level, tileX, tileY);
        PacketOpenContainer packet = PacketOpenContainer.ObjectEntity(
                WaystoneReworkMod.WAYSTONE_MENU_CONTAINER,
                oe,
                content
        );
        ContainerRegistry.openAndSendContainer(client, packet);
        return true;
    }
}
