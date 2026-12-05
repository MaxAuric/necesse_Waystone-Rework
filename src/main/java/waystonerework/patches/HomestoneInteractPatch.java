package waystonerework.patches;

import necesse.engine.localization.message.LocalMessage;
import necesse.engine.modLoader.annotations.ModMethodPatch;
import necesse.engine.network.Packet;
import necesse.engine.network.packet.PacketOpenContainer;
import necesse.engine.network.server.ServerClient;
import necesse.engine.registries.ContainerRegistry;
import necesse.engine.world.worldData.SettlementsWorldData;
import necesse.entity.mobs.PlayerMob;
import necesse.level.gameObject.HomestoneObject;
import necesse.level.maps.Level;
import necesse.level.maps.levelData.settlementData.NetworkSettlementData;
import necesse.level.maps.levelData.settlementData.ServerSettlementData;
import net.bytebuddy.asm.Advice;
import waystonerework.WaystoneReworkMod;
import waystonerework.containers.ReworkedHomestoneContainer;
import waystonerework.world.WaystoneNetworkWorldData;

/**
 * Intercepts HomestoneObject.interact so it opens our vertically-split
 * ReworkedHomestoneContainer instead of the vanilla HomestoneContainer.
 */
@ModMethodPatch(
        target = HomestoneObject.class,
        name = "interact",
        arguments = {Level.class, int.class, int.class, PlayerMob.class}
)
public class HomestoneInteractPatch {

    @Advice.OnMethodEnter(skipOn = Advice.OnNonDefaultValue.class)
    static boolean onEnter(
            @Advice.Argument(0) Level level,
            @Advice.Argument(1) int tileX,
            @Advice.Argument(2) int tileY,
            @Advice.Argument(3) PlayerMob player
    ) {
        return openReworkedHomestone(level, tileX, tileY, player);
    }

    public static boolean openReworkedHomestone(Level level, int tileX, int tileY, PlayerMob player) {
        if (level == null || !level.isServer()) {
            return true; // Skip vanilla on client too (client does nothing in vanilla interact)
        }
        if (player == null || !player.isServerClient()) {
            return true;
        }
        ServerClient client = player.getServerClient();
        SettlementsWorldData settlementsData = SettlementsWorldData.getSettlementsData(level);
        ServerSettlementData settlement = settlementsData != null
                ? settlementsData.getServerDataAtTile(level.getIdentifier(), tileX, tileY)
                : null;

        if (settlement != null) {
            // Ensure this Homestone is registered in our WorldData with live privacy flag
            NetworkSettlementData netData = settlementsData.getNetworkData(settlement.uniqueID);
            boolean isPrivate = netData != null ? netData.isPrivate() : true;
            WaystoneNetworkWorldData network = WaystoneNetworkWorldData.getData(level);
            if (network != null) {
                network.registerHomestone(settlement.uniqueID, level.getIdentifier(), tileX, tileY, isPrivate);
            }
            Packet content = ReworkedHomestoneContainer.getReworkedContainerContent(settlement, level, client);
            PacketOpenContainer packet = PacketOpenContainer.SettlementLevelObject(
                    WaystoneReworkMod.REWORKED_HOMESTONE_CONTAINER,
                    settlement,
                    tileX,
                    tileY,
                    content
            );
            ContainerRegistry.openAndSendContainer(client, packet);
        } else {
            client.sendChatMessage(new LocalMessage("ui", "homestonenosettlement"));
        }
        return true;
    }
}
