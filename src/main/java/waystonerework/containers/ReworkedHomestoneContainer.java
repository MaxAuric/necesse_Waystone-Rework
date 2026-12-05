package waystonerework.containers;

import necesse.engine.network.NetworkClient;
import necesse.engine.network.Packet;
import necesse.engine.network.PacketReader;
import necesse.engine.network.PacketWriter;
import necesse.engine.network.server.ServerClient;
import necesse.inventory.container.customAction.IntCustomAction;
import necesse.inventory.container.object.HomestoneContainer;
import necesse.inventory.container.settlement.events.SettlementDataEvent;
import necesse.level.maps.Level;
import necesse.level.maps.LevelObject;
import necesse.level.maps.levelData.settlementData.ServerSettlementData;
import necesse.level.maps.levelData.settlementData.Waystone;
import waystonerework.world.WaystoneNetworkWorldData;

import java.util.ArrayList;
import java.util.List;

/**
 * Extended HomestoneContainer that keeps all native local Waystone features
 * (teleport, rename, reorder, live HomestoneUpdateEvent sync) and adds
 * inter-settlement Homestone teleportation for the player and their PlayerTeam.
 */
public class ReworkedHomestoneContainer extends HomestoneContainer {

    // IMPORTANT: Do NOT initialize these fields inline (= "" / = new ArrayList<>()),
    // because super(...) calls update(content) BEFORE subclass field initializers run!
    public String currentSettlementName;
    public ArrayList<WaystoneNetworkWorldData.HomestoneDestination> otherHomestones;
    public final IntCustomAction teleportToHomestone;

    public ReworkedHomestoneContainer(
            NetworkClient client,
            int uniqueSeed,
            SettlementDataEvent settlement,
            LevelObject levelObject,
            Packet content
    ) {
        super(client, uniqueSeed, settlement, levelObject, content);
        if (this.currentSettlementName == null) {
            this.currentSettlementName = "";
        }
        if (this.otherHomestones == null) {
            this.otherHomestones = new ArrayList<>();
        }

        this.teleportToHomestone = this.registerAction(new IntCustomAction() {
            @Override
            protected void run(int targetSettlementID) {
                if (client.isServer()) {
                    ServerClient serverClient = client.getServerClient();
                    Level level = serverClient.getLevel();
                    WaystoneNetworkWorldData network = WaystoneNetworkWorldData.getData(level);
                    if (network != null) {
                        network.teleportToHomestone(level, serverClient, targetSettlementID);
                    }
                }
            }
        });
    }

    @Override
    public void update(Packet content) {
        PacketReader reader = new PacketReader(content);
        this.maxWaystones = reader.getNextShortUnsigned();
        int count = reader.getNextShortUnsigned();
        this.waystones = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            this.waystones.add(new Waystone(reader));
        }
        // Only the initial open packet carries the inter-settlement Homestone list;
        // subsequent HomestoneUpdateEvent packets only carry local waystones.
        if (reader.hasNext()) {
            this.currentSettlementName = reader.getNextString();
            int hsCount = reader.getNextShortUnsigned();
            this.otherHomestones = new ArrayList<>(hsCount);
            for (int i = 0; i < hsCount; i++) {
                int id = reader.getNextInt();
                String name = reader.getNextString();
                this.otherHomestones.add(new WaystoneNetworkWorldData.HomestoneDestination(id, name));
            }
        }
    }

    public static Packet getReworkedContainerContent(ServerSettlementData settlement, Level level, ServerClient client) {
        Packet content = new Packet();
        PacketWriter writer = new PacketWriter(content);

        // 1. Vanilla prefix (local Waystones)
        writer.putNextShortUnsigned(settlement.getMaxWaystones());
        ArrayList<Waystone> waystones = settlement.getWaystones();
        writer.putNextShortUnsigned(waystones.size());
        for (Waystone ws : waystones) {
            ws.writePacket(writer);
        }

        // 2. Inter-settlement Homestones suffix
        String settlementName = settlement.getSettlementName() != null
                ? settlement.getSettlementName().translate()
                : "";
        writer.putNextString(settlementName);

        WaystoneNetworkWorldData network = WaystoneNetworkWorldData.getData(level);
        List<WaystoneNetworkWorldData.HomestoneDestination> destinations = network != null
                ? network.getAccessibleOtherHomestones(level, client, settlement.uniqueID)
                : new ArrayList<>();

        writer.putNextShortUnsigned(destinations.size());
        for (WaystoneNetworkWorldData.HomestoneDestination dest : destinations) {
            writer.putNextInt(dest.settlementUniqueID);
            writer.putNextString(dest.settlementName);
        }
        return content;
    }
}
