package waystonerework.containers;

import necesse.engine.localization.message.LocalMessage;
import necesse.engine.network.NetworkClient;
import necesse.engine.network.Packet;
import necesse.engine.network.PacketReader;
import necesse.engine.network.PacketWriter;
import necesse.engine.network.server.ServerClient;
import necesse.engine.util.LevelIdentifier;
import necesse.engine.util.TeleportResult;
import necesse.engine.world.worldData.SettlementsWorldData;
import necesse.entity.levelEvent.TeleportEvent;
import necesse.entity.objectEntity.ObjectEntity;
import necesse.entity.objectEntity.WaystoneObjectEntity;
import necesse.inventory.container.Container;
import necesse.inventory.container.customAction.EmptyCustomAction;
import necesse.inventory.container.customAction.IntCustomAction;
import necesse.level.gameObject.HomestoneObject;
import necesse.level.gameObject.WaystoneObject;
import necesse.level.maps.Level;
import necesse.level.maps.LevelObject;
import necesse.level.maps.levelData.settlementData.CachedSettlementData;
import necesse.level.maps.levelData.settlementData.ServerSettlementData;
import necesse.level.maps.levelData.settlementData.Waystone;

import java.awt.Point;
import java.util.ArrayList;

/**
 * Container for the Waystone local mini-menu:
 * - First option: teleport to the settlement's Homestone
 * - Below: teleport directly to any other local Waystone in the same settlement
 */
public class WaystoneMenuContainer extends Container {

    public static class WaystoneEntry {
        public final int index;
        public final String name;

        public WaystoneEntry(int index, String name) {
            this.index = index;
            this.name = name;
        }
    }

    public final WaystoneObjectEntity objectEntity;
    public final LevelObject levelObject;
    public final int settlementUniqueID;
    public final String settlementName;
    public final boolean hasHomestone;
    public final ArrayList<WaystoneEntry> otherWaystones = new ArrayList<>();

    public final EmptyCustomAction teleportToHomestone;
    public final IntCustomAction teleportToWaystone;

    public WaystoneMenuContainer(NetworkClient client, int uniqueSeed, ObjectEntity objectEntity, Packet content) {
        super(client, uniqueSeed);
        this.objectEntity = (objectEntity instanceof WaystoneObjectEntity) ? (WaystoneObjectEntity) objectEntity : null;
        this.levelObject = (this.objectEntity != null && this.objectEntity.getLevel() != null)
                ? this.objectEntity.getLevel().getLevelObject(this.objectEntity.tileX, this.objectEntity.tileY)
                : null;

        PacketReader reader = new PacketReader(content);
        this.settlementUniqueID = reader.getNextInt();
        this.settlementName = reader.getNextString();
        this.hasHomestone = reader.getNextBoolean();
        int count = reader.getNextShortUnsigned();
        for (int i = 0; i < count; i++) {
            int idx = reader.getNextShortUnsigned();
            String name = reader.getNextString();
            this.otherWaystones.add(new WaystoneEntry(idx, name));
        }

        this.teleportToHomestone = this.registerAction(new EmptyCustomAction() {
            @Override
            protected void run() {
                if (client.isServer()) {
                    handleTeleportToHomestone(client.getServerClient());
                }
            }
        });

        this.teleportToWaystone = this.registerAction(new IntCustomAction() {
            @Override
            protected void run(int waystoneIndex) {
                if (client.isServer()) {
                    handleTeleportToWaystone(client.getServerClient(), waystoneIndex);
                }
            }
        });
    }

    private void handleTeleportToHomestone(ServerClient serverClient) {
        if (serverClient == null || serverClient.playerMob == null || this.settlementUniqueID == 0) {
            return;
        }
        Level sourceLevel = serverClient.getLevel();
        SettlementsWorldData settlementsData = SettlementsWorldData.getSettlementsData(sourceLevel);
        if (settlementsData == null) {
            return;
        }
        CachedSettlementData cached = settlementsData.getCachedData(this.settlementUniqueID);
        if (cached == null) {
            serverClient.sendChatMessage(new LocalMessage("ui", "waystoneinvalidhome"));
            return;
        }

        sourceLevel.entityManager.events.addHidden(new TeleportEvent(
                serverClient,
                0,
                cached.levelIdentifier,
                0f,
                null,
                targetLevel -> {
                    if (targetLevel == null) {
                        return new TeleportResult(false, null);
                    }
                    ServerSettlementData settlement = SettlementsWorldData.getSettlementsData(targetLevel)
                            .getOrLoadServerData(this.settlementUniqueID);
                    if (settlement == null || settlement.getHomestoneTile() == null) {
                        serverClient.sendChatMessage(new LocalMessage("ui", "waystoneinvalidhome"));
                        return new TeleportResult(false, null);
                    }
                    Point hsTile = settlement.getHomestoneTile();
                    targetLevel.regionManager.ensureTileIsLoaded(hsTile.x, hsTile.y);
                    if (!(targetLevel.getObject(hsTile.x, hsTile.y) instanceof HomestoneObject)) {
                        serverClient.sendChatMessage(new LocalMessage("ui", "waystoneinvalidhome"));
                        return new TeleportResult(false, null);
                    }
                    Point spawnPos = Waystone.findTeleportLocation(targetLevel, hsTile.x, hsTile.y, serverClient.playerMob);
                    if (spawnPos == null) {
                        spawnPos = new Point(hsTile.x * 32 + 16, hsTile.y * 32 + 16);
                    }
                    serverClient.closeContainer(true);
                    return new TeleportResult(true, spawnPos);
                }
        ));
    }

    private void handleTeleportToWaystone(ServerClient serverClient, int waystoneIndex) {
        if (serverClient == null || serverClient.playerMob == null || this.settlementUniqueID == 0) {
            return;
        }
        Level sourceLevel = serverClient.getLevel();
        SettlementsWorldData settlementsData = SettlementsWorldData.getSettlementsData(sourceLevel);
        if (settlementsData == null) {
            return;
        }
        ServerSettlementData settlement = settlementsData.getOrLoadServerData(this.settlementUniqueID);
        if (settlement == null) {
            serverClient.sendChatMessage(new LocalMessage("ui", "waystoneinvalidhome"));
            return;
        }
        ArrayList<Waystone> waystones = settlement.getWaystones();
        if (waystoneIndex < 0 || waystoneIndex >= waystones.size()) {
            serverClient.sendChatMessage(new LocalMessage("ui", "waystoneinvalid"));
            return;
        }
        final Waystone target = waystones.get(waystoneIndex);
        final LevelIdentifier destLevelId = target.destination;
        final int destTileX = target.tileX;
        final int destTileY = target.tileY;

        sourceLevel.entityManager.events.addHidden(new TeleportEvent(
                serverClient,
                0,
                destLevelId,
                0f,
                null,
                targetLevel -> {
                    if (targetLevel == null) {
                        return new TeleportResult(false, null);
                    }
                    targetLevel.regionManager.ensureTileIsLoaded(destTileX, destTileY);
                    if (!(targetLevel.getObject(destTileX, destTileY) instanceof WaystoneObject)) {
                        serverClient.sendChatMessage(new LocalMessage("ui", "waystoneinvalid"));
                        return new TeleportResult(false, null);
                    }
                    Point spawnPos = Waystone.findTeleportLocation(targetLevel, destTileX, destTileY, serverClient.playerMob);
                    if (spawnPos == null) {
                        spawnPos = new Point(destTileX * 32 + 16, destTileY * 32 + 16);
                    }
                    serverClient.closeContainer(true);
                    return new TeleportResult(true, spawnPos);
                }
        ));
    }

    @Override
    public boolean isValid(ServerClient client) {
        if (!super.isValid(client)) {
            return false;
        }
        if (this.levelObject == null || this.levelObject.hasChanged()) {
            return false;
        }
        return client.playerMob != null && this.levelObject.isInInteractRange(client.playerMob);
    }

    public static Packet getContainerContent(
            ServerSettlementData settlement,
            Level currentLevel,
            int currentTileX,
            int currentTileY
    ) {
        Packet packet = new Packet();
        PacketWriter writer = new PacketWriter(packet);

        writer.putNextInt(settlement.uniqueID);
        String name = settlement.getSettlementName() != null ? settlement.getSettlementName().translate() : "";
        writer.putNextString(name);

        Point hsTile = settlement.getHomestoneTile();
        boolean hasHomestone = hsTile != null;
        writer.putNextBoolean(hasHomestone);

        ArrayList<Waystone> all = settlement.getWaystones();
        ArrayList<WaystoneEntry> others = new ArrayList<>();
        for (int i = 0; i < all.size(); i++) {
            Waystone ws = all.get(i);
            if (ws.matches(currentLevel, currentTileX, currentTileY)) {
                continue;
            }
            String wsName = (ws.name != null && !ws.name.isEmpty()) ? ws.name : ("Waystone #" + (i + 1));
            others.add(new WaystoneEntry(i, wsName));
        }

        writer.putNextShortUnsigned(others.size());
        for (WaystoneEntry entry : others) {
            writer.putNextShortUnsigned(entry.index);
            writer.putNextString(entry.name);
        }
        return packet;
    }
}
