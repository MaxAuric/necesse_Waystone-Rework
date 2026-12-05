package waystonerework.world;

import necesse.engine.localization.message.LocalMessage;
import necesse.engine.network.server.ServerClient;
import necesse.engine.save.LoadData;
import necesse.engine.save.SaveData;
import necesse.engine.util.LevelIdentifier;
import necesse.engine.util.TeleportResult;
import necesse.engine.world.WorldEntity;
import necesse.engine.world.worldData.SettlementsWorldData;
import necesse.engine.world.worldData.WorldData;
import necesse.entity.levelEvent.TeleportEvent;
import necesse.level.gameObject.GameObject;
import necesse.level.gameObject.HomestoneObject;
import necesse.level.maps.Level;
import necesse.level.maps.levelData.settlementData.CachedSettlementData;
import necesse.level.maps.levelData.settlementData.NetworkSettlementData;
import necesse.level.maps.levelData.settlementData.ServerSettlementData;
import necesse.level.maps.levelData.settlementData.Waystone;

import java.awt.Point;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * Persistent WorldData for Waystone Rework:
 * - Tracks all Homestones across settlements (max 1 per settlement).
 * - Dynamically resolves live settlement names and respects Public vs Private settlements
 *   (Public: accessible to all players; Private: owner or same PlayerTeam only).
 * - Handles safe cross-level / cross-region teleportation with stale-entry cleanup.
 */
public class WaystoneNetworkWorldData extends WorldData {

    public static final String DATA_ID = "waystonereworknetwork";

    private final Map<Integer, HomestoneRecord> homestones = new HashMap<>();

    public static class HomestoneRecord {
        public final int settlementUniqueID;
        public final LevelIdentifier levelIdentifier;
        public final int tileX;
        public final int tileY;
        public boolean isPrivate;

        public HomestoneRecord(int settlementUniqueID, LevelIdentifier levelIdentifier, int tileX, int tileY, boolean isPrivate) {
            this.settlementUniqueID = settlementUniqueID;
            this.levelIdentifier = levelIdentifier;
            this.tileX = tileX;
            this.tileY = tileY;
            this.isPrivate = isPrivate;
        }
    }

    public static class HomestoneDestination {
        public final int settlementUniqueID;
        public final String settlementName;

        public HomestoneDestination(int settlementUniqueID, String settlementName) {
            this.settlementUniqueID = settlementUniqueID;
            this.settlementName = settlementName;
        }
    }

    public static WaystoneNetworkWorldData getData(WorldEntity worldEntity) {
        if (worldEntity == null) {
            return null;
        }
        WorldData existing = worldEntity.getWorldData(DATA_ID);
        if (existing instanceof WaystoneNetworkWorldData) {
            return (WaystoneNetworkWorldData) existing;
        }
        WaystoneNetworkWorldData created = new WaystoneNetworkWorldData();
        worldEntity.addWorldData(DATA_ID, created);
        return created;
    }

    public static WaystoneNetworkWorldData getData(Level level) {
        if (level == null || level.getWorldEntity() == null) {
            return null;
        }
        return getData(level.getWorldEntity());
    }

    @Override
    public void addSaveData(SaveData save) {
        super.addSaveData(save);
        SaveData hsList = new SaveData("HOMESTONES");
        for (HomestoneRecord rec : homestones.values()) {
            SaveData entry = new SaveData("ENTRY");
            entry.addInt("settlementUniqueID", rec.settlementUniqueID);
            entry.addSafeString("levelIdentifier", rec.levelIdentifier.stringID);
            entry.addInt("tileX", rec.tileX);
            entry.addInt("tileY", rec.tileY);
            entry.addBoolean("isPrivate", rec.isPrivate);
            hsList.addSaveData(entry);
        }
        save.addSaveData(hsList);
    }

    @Override
    public void applyLoadData(LoadData save) {
        super.applyLoadData(save);
        homestones.clear();
        LoadData hsList = save.getFirstLoadDataByName("HOMESTONES");
        if (hsList != null) {
            for (LoadData entry : hsList.getLoadDataByName("ENTRY")) {
                try {
                    int settlementID = entry.getInt("settlementUniqueID", 0, false);
                    String levelStr = entry.getSafeString("levelIdentifier", null, false);
                    int tileX = entry.getInt("tileX", 0, false);
                    int tileY = entry.getInt("tileY", 0, false);
                    boolean isPrivate = entry.getBoolean("isPrivate", true, false);
                    if (settlementID != 0 && levelStr != null && !levelStr.isEmpty()) {
                        homestones.put(settlementID, new HomestoneRecord(
                                settlementID,
                                new LevelIdentifier(levelStr),
                                tileX,
                                tileY,
                                isPrivate
                        ));
                    }
                } catch (Exception ignored) {
                    // Skip malformed entry safely
                }
            }
        }
    }

    public void registerHomestone(int settlementUniqueID, LevelIdentifier levelIdentifier, int tileX, int tileY, boolean isPrivate) {
        if (settlementUniqueID == 0 || levelIdentifier == null) {
            return;
        }
        homestones.put(settlementUniqueID, new HomestoneRecord(settlementUniqueID, levelIdentifier, tileX, tileY, isPrivate));
    }

    public void registerHomestone(int settlementUniqueID, LevelIdentifier levelIdentifier, int tileX, int tileY) {
        HomestoneRecord existing = homestones.get(settlementUniqueID);
        boolean priv = existing != null ? existing.isPrivate : true;
        registerHomestone(settlementUniqueID, levelIdentifier, tileX, tileY, priv);
    }

    public void updatePrivacy(int settlementUniqueID, boolean isPrivate) {
        HomestoneRecord rec = homestones.get(settlementUniqueID);
        if (rec != null) {
            rec.isPrivate = isPrivate;
        }
    }

    public void unregisterHomestone(int settlementUniqueID) {
        homestones.remove(settlementUniqueID);
    }

    public HomestoneRecord getHomestone(int settlementUniqueID) {
        return homestones.get(settlementUniqueID);
    }

    /**
     * Scans currently loaded settlements to auto-discover Homestones placed before the mod
     * was installed and keep privacy flags up to date.
     */
    public void syncLoadedSettlements(Level level) {
        if (level == null || !level.isServer()) {
            return;
        }
        SettlementsWorldData settlementsData = SettlementsWorldData.getSettlementsData(level);
        if (settlementsData == null) {
            return;
        }
        settlementsData.streamSettlements().forEach(cached -> {
            if (cached == null || cached.uniqueID == 0) {
                return;
            }
            NetworkSettlementData netData = settlementsData.getNetworkData(cached.uniqueID);
            ServerSettlementData serverData = settlementsData.getServerData(cached.uniqueID);
            if (serverData != null) {
                Point hsTile = serverData.getHomestoneTile();
                boolean isPrivate = netData != null ? netData.isPrivate() : true;
                if (hsTile != null) {
                    registerHomestone(cached.uniqueID, cached.levelIdentifier, hsTile.x, hsTile.y, isPrivate);
                } else {
                    homestones.remove(cached.uniqueID);
                }
            } else if (netData != null) {
                updatePrivacy(cached.uniqueID, netData.isPrivate());
            }
        });
    }

    private boolean canClientAccessHomestone(
            SettlementsWorldData settlementsData,
            HomestoneRecord record,
            CachedSettlementData cached,
            ServerClient client
    ) {
        NetworkSettlementData netData = settlementsData.getNetworkData(record.settlementUniqueID);
        if (netData != null) {
            record.isPrivate = netData.isPrivate();
            return netData.doesClientHaveAccess(client);
        }
        // Unloaded settlement: if public (!isPrivate), allow anyone; if private, check owner/team
        if (!record.isPrivate) {
            return true;
        }
        return cached.hasAccess(client);
    }

    /**
     * Returns all accessible Homestones belonging to OTHER settlements:
     * - Public settlements: visible to everyone
     * - Private settlements: visible only to owner or members of the same PlayerTeam
     * Always uses the live settlement name.
     */
    public List<HomestoneDestination> getAccessibleOtherHomestones(Level level, ServerClient client, int excludeSettlementID) {
        List<HomestoneDestination> result = new ArrayList<>();
        if (level == null || !level.isServer() || client == null) {
            return result;
        }
        syncLoadedSettlements(level);

        SettlementsWorldData settlementsData = SettlementsWorldData.getSettlementsData(level);
        if (settlementsData == null) {
            return result;
        }

        Iterator<Map.Entry<Integer, HomestoneRecord>> it = homestones.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<Integer, HomestoneRecord> mapEntry = it.next();
            int settlementID = mapEntry.getKey();
            HomestoneRecord record = mapEntry.getValue();
            CachedSettlementData cached = settlementsData.getCachedData(settlementID);
            if (cached == null) {
                it.remove();
                continue;
            }
            if (settlementID == excludeSettlementID) {
                continue;
            }
            if (!canClientAccessHomestone(settlementsData, record, cached, client)) {
                continue;
            }
            String liveName = cached.getName() != null ? cached.getName().translate() : ("Settlement #" + settlementID);
            result.add(new HomestoneDestination(settlementID, liveName));
        }

        result.sort(Comparator.comparing(d -> d.settlementName.toLowerCase()));
        return result;
    }

    /**
     * Validates permissions (public or owner/team) and teleports safely to another settlement's Homestone.
     */
    public void teleportToHomestone(Level sourceLevel, ServerClient client, int targetSettlementID) {
        if (sourceLevel == null || !sourceLevel.isServer() || client == null || client.playerMob == null) {
            return;
        }
        SettlementsWorldData settlementsData = SettlementsWorldData.getSettlementsData(sourceLevel);
        if (settlementsData == null) {
            return;
        }
        HomestoneRecord record = homestones.get(targetSettlementID);
        CachedSettlementData cached = settlementsData.getCachedData(targetSettlementID);
        if (record == null || cached == null) {
            homestones.remove(targetSettlementID);
            client.sendChatMessage(new LocalMessage("ui", "homestoneinvalid"));
            return;
        }
        if (!canClientAccessHomestone(settlementsData, record, cached, client)) {
            client.sendChatMessage(new LocalMessage("misc", "settlementnoaccess"));
            return;
        }

        final LevelIdentifier targetLevelId = record.levelIdentifier;
        final int targetTileX = record.tileX;
        final int targetTileY = record.tileY;

        sourceLevel.entityManager.events.addHidden(new TeleportEvent(
                client,
                0,
                targetLevelId,
                0f,
                null,
                targetLevel -> {
                    if (targetLevel == null) {
                        return new TeleportResult(false, null);
                    }
                    SettlementsWorldData targetSettlements = SettlementsWorldData.getSettlementsData(targetLevel);
                    ServerSettlementData targetSettlement = targetSettlements.getOrLoadServerData(targetSettlementID);
                    NetworkSettlementData targetNet = targetSettlements.getNetworkData(targetSettlementID);
                    if (targetNet != null && !targetNet.doesClientHaveAccess(client)) {
                        WaystoneNetworkWorldData data = WaystoneNetworkWorldData.getData(targetLevel);
                        if (data != null) {
                            data.updatePrivacy(targetSettlementID, targetNet.isPrivate());
                        }
                        client.sendChatMessage(new LocalMessage("misc", "settlementnoaccess"));
                        return new TeleportResult(false, null);
                    }

                    int actualX = targetTileX;
                    int actualY = targetTileY;
                    if (targetSettlement != null && targetSettlement.getHomestoneTile() != null) {
                        Point p = targetSettlement.getHomestoneTile();
                        actualX = p.x;
                        actualY = p.y;
                    }
                    GameObject obj = targetLevel.getObject(actualX, actualY);
                    if (!(obj instanceof HomestoneObject)) {
                        WaystoneNetworkWorldData data = WaystoneNetworkWorldData.getData(targetLevel);
                        if (data != null) {
                            data.unregisterHomestone(targetSettlementID);
                        }
                        client.sendChatMessage(new LocalMessage("ui", "homestoneinvalid"));
                        return new TeleportResult(false, null);
                    }
                    Point spawnPos = Waystone.findTeleportLocation(targetLevel, actualX, actualY, client.playerMob);
                    if (spawnPos == null) {
                        spawnPos = new Point(actualX * 32 + 16, actualY * 32 + 16);
                    }
                    client.closeContainer(true);
                    return new TeleportResult(true, spawnPos);
                }
        ));
    }
}
