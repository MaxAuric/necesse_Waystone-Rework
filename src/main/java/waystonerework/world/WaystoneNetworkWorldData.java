package waystonerework.world;

import necesse.engine.localization.message.LocalMessage;
import necesse.engine.network.server.Server;
import necesse.engine.network.server.ServerClient;
import necesse.engine.save.LoadData;
import necesse.engine.save.SaveData;
import necesse.engine.util.LevelIdentifier;
import necesse.engine.util.TeleportResult;
import necesse.engine.world.WorldEntity;
import necesse.engine.world.worldData.SettlementsWorldData;
import necesse.engine.world.worldData.WorldData;
import necesse.entity.levelEvent.TeleportEvent;
import necesse.entity.objectEntity.ObjectEntity;
import necesse.level.gameObject.GameObject;
import necesse.level.gameObject.HomestoneObject;
import necesse.level.maps.Level;
import necesse.level.maps.levelData.settlementData.CachedSettlementData;
import necesse.level.maps.levelData.settlementData.NetworkSettlementData;
import necesse.level.maps.levelData.settlementData.ServerSettlementData;
import necesse.level.maps.levelData.settlementData.Waystone;
import waystonerework.objects.GlobalPortalObjectEntity;
import waystonerework.objects.GlobalstoneObject;
import waystonerework.objects.ValheimPortalObject;

import java.awt.Point;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Persistent WorldData for Waystone Rework:
 * 1. Inter-settlement Homestones (max 1 per settlement, public/private aware).
 * 2. Global Portal Network (Valheim Portals & Necesse Globalstones, exact 1-to-1 pairing,
 *    Incursion & same-settlement blocking, global/team/personal permission modes).
 * 3. World-level admin settings (/portalstyle, /portalmode) and per-player /portal sharing.
 */
public class WaystoneNetworkWorldData extends WorldData {

    public static final String DATA_ID = "waystonereworknetwork";
    public static final int MAX_PORTAL_NAME_LENGTH = 20;
    public static final long PORTAL_COOLDOWN_MS = 2800L;

    public static final String STYLE_VALHEIM = "valheim";
    public static final String STYLE_NECESSE = "necesse";

    public static final String MODE_GLOBAL = "global";
    public static final String MODE_TEAM = "team";
    public static final String MODE_PERSONAL = "personal";

    private final Map<Integer, HomestoneRecord> homestones = new HashMap<>();
    private final Map<String, PortalRecord> portals = new HashMap<>();
    private final Set<Long> personalPublicAuths = new HashSet<>();
    private final Map<Long, Long> portalTeleportCooldowns = new HashMap<>();

    private String portalStyle = STYLE_VALHEIM;
    private String portalMode = MODE_GLOBAL;
    private long nextNamedSequence = 0L;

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

    public static class PortalRecord {
        public final String key;
        public final LevelIdentifier levelIdentifier;
        public final int tileX;
        public final int tileY;
        public final boolean isGlobalstone;
        public final long ownerAuth;
        public final String ownerName;
        public final int teamID;
        public String portalName;
        public long namedSequence;

        public PortalRecord(
                LevelIdentifier levelIdentifier,
                int tileX,
                int tileY,
                boolean isGlobalstone,
                long ownerAuth,
                String ownerName,
                int teamID,
                String portalName,
                long namedSequence
        ) {
            this.key = makePortalKey(levelIdentifier, tileX, tileY);
            this.levelIdentifier = levelIdentifier;
            this.tileX = tileX;
            this.tileY = tileY;
            this.isGlobalstone = isGlobalstone;
            this.ownerAuth = ownerAuth;
            this.ownerName = ownerName != null ? ownerName : "";
            this.teamID = teamID;
            this.portalName = sanitizePortalName(portalName);
            this.namedSequence = namedSequence;
        }
    }

    public enum PortalLinkStatus {
        UNNAMED,
        UNPAIRED,
        DUPLICATE_CONFLICT,
        SAME_SETTLEMENT_BLOCKED,
        INCURSION_BLOCKED,
        LINKED
    }

    public static String makePortalKey(LevelIdentifier levelIdentifier, int tileX, int tileY) {
        return levelIdentifier.stringID + ":" + tileX + ":" + tileY;
    }

    public static String sanitizePortalName(String name) {
        if (name == null) {
            return "";
        }
        // Strictly alphanumeric [A-Za-z0-9] only, case-sensitive, max 20 chars
        String cleaned = name.replaceAll("[^a-zA-Z0-9]", "");
        if (cleaned.length() > MAX_PORTAL_NAME_LENGTH) {
            cleaned = cleaned.substring(0, MAX_PORTAL_NAME_LENGTH);
        }
        return cleaned;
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

        save.addSafeString("portalStyle", portalStyle);
        save.addSafeString("portalMode", portalMode);
        save.addLong("nextNamedSequence", nextNamedSequence);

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

        SaveData pList = new SaveData("PORTALS");
        for (PortalRecord rec : portals.values()) {
            SaveData entry = new SaveData("PORTAL");
            entry.addSafeString("levelIdentifier", rec.levelIdentifier.stringID);
            entry.addInt("tileX", rec.tileX);
            entry.addInt("tileY", rec.tileY);
            entry.addBoolean("isGlobalstone", rec.isGlobalstone);
            entry.addLong("ownerAuth", rec.ownerAuth);
            entry.addSafeString("ownerName", rec.ownerName);
            entry.addInt("teamID", rec.teamID);
            entry.addSafeString("portalName", rec.portalName);
            entry.addLong("namedSequence", rec.namedSequence);
            pList.addSaveData(entry);
        }
        save.addSaveData(pList);

        SaveData authList = new SaveData("PERSONAL_PUBLIC_AUTHS");
        for (Long auth : personalPublicAuths) {
            authList.addLong("auth", auth);
        }
        save.addSaveData(authList);
    }

    @Override
    public void applyLoadData(LoadData save) {
        super.applyLoadData(save);

        String loadedStyle = save.getSafeString("portalStyle", STYLE_VALHEIM, false);
        this.portalStyle = STYLE_NECESSE.equalsIgnoreCase(loadedStyle) ? STYLE_NECESSE : STYLE_VALHEIM;

        String loadedMode = save.getSafeString("portalMode", MODE_GLOBAL, false);
        if (MODE_TEAM.equalsIgnoreCase(loadedMode)) {
            this.portalMode = MODE_TEAM;
        } else if (MODE_PERSONAL.equalsIgnoreCase(loadedMode)) {
            this.portalMode = MODE_PERSONAL;
        } else {
            this.portalMode = MODE_GLOBAL;
        }

        this.nextNamedSequence = save.getLong("nextNamedSequence", 0L, false);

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
                }
            }
        }

        portals.clear();
        LoadData pList = save.getFirstLoadDataByName("PORTALS");
        if (pList != null) {
            for (LoadData entry : pList.getLoadDataByName("PORTAL")) {
                try {
                    String levelStr = entry.getSafeString("levelIdentifier", null, false);
                    int tileX = entry.getInt("tileX", 0, false);
                    int tileY = entry.getInt("tileY", 0, false);
                    boolean isGlobalstone = entry.getBoolean("isGlobalstone", false, false);
                    long ownerAuth = entry.getLong("ownerAuth", -1L, false);
                    String ownerName = entry.getSafeString("ownerName", "", false);
                    int teamID = entry.getInt("teamID", -1, false);
                    String portalName = entry.getSafeString("portalName", "", false);
                    long namedSeq = entry.getLong("namedSequence", 0L, false);
                    if (namedSeq > this.nextNamedSequence) {
                        this.nextNamedSequence = namedSeq;
                    }
                    if (levelStr != null && !levelStr.isEmpty()) {
                        PortalRecord rec = new PortalRecord(
                                new LevelIdentifier(levelStr),
                                tileX,
                                tileY,
                                isGlobalstone,
                                ownerAuth,
                                ownerName,
                                teamID,
                                portalName,
                                namedSeq
                        );
                        portals.put(rec.key, rec);
                    }
                } catch (Exception ignored) {
                }
            }
        }

        personalPublicAuths.clear();
        LoadData authList = save.getFirstLoadDataByName("PERSONAL_PUBLIC_AUTHS");
        if (authList != null) {
            for (LoadData item : authList.getLoadDataByName("auth")) {
                try {
                    personalPublicAuths.add(Long.parseLong(item.getData()));
                } catch (Exception ignored) {
                }
            }
        }
    }

    // =========================================================================
    // WORLD SETTINGS (/portalstyle, /portalmode, /portal)
    // =========================================================================

    public String getPortalStyle() {
        return portalStyle;
    }

    public void setPortalStyle(String style) {
        this.portalStyle = STYLE_NECESSE.equalsIgnoreCase(style) ? STYLE_NECESSE : STYLE_VALHEIM;
    }

    public String getPortalMode() {
        return portalMode;
    }

    public void setPortalMode(String mode, Server server) {
        if (MODE_TEAM.equalsIgnoreCase(mode)) {
            this.portalMode = MODE_TEAM;
        } else if (MODE_PERSONAL.equalsIgnoreCase(mode)) {
            this.portalMode = MODE_PERSONAL;
        } else {
            this.portalMode = MODE_GLOBAL;
        }
        refreshAllLoadedPortals(server);
    }

    public boolean isPersonalPublic(long auth) {
        return personalPublicAuths.contains(auth);
    }

    public boolean togglePersonalPublic(long auth) {
        if (personalPublicAuths.contains(auth)) {
            personalPublicAuths.remove(auth);
            return false;
        } else {
            personalPublicAuths.add(auth);
            return true;
        }
    }

    // =========================================================================
    // HOMESTONE NETWORK (PHASE 3)
    // =========================================================================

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
        if (!record.isPrivate) {
            return true;
        }
        return cached.hasAccess(client);
    }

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
                    // CRITICAL: Ensure distant/unloaded region is loaded before reading getObject!
                    targetLevel.regionManager.ensureTileIsLoaded(actualX, actualY);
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

    // =========================================================================
    // GLOBAL PORTAL NETWORK (PHASE 4: VALHEIM PORTAL + GLOBALSTONE)
    // =========================================================================

    public PortalRecord registerPortal(
            Level level,
            int tileX,
            int tileY,
            boolean isGlobalstone,
            long ownerAuth,
            String ownerName,
            int teamID,
            String portalName
    ) {
        if (level == null || !level.isServer()) {
            return null;
        }
        String sanitized = sanitizePortalName(portalName);
        long seq = sanitized.isEmpty() ? 0L : ++this.nextNamedSequence;
        PortalRecord rec = new PortalRecord(
                level.getIdentifier(),
                tileX,
                tileY,
                isGlobalstone,
                ownerAuth,
                ownerName,
                teamID,
                sanitized,
                seq
        );
        portals.put(rec.key, rec);
        refreshAllLoadedPortals(level.getServer());
        return rec;
    }

    public void unregisterPortal(Level level, int tileX, int tileY) {
        if (level == null || !level.isServer()) {
            return;
        }
        String key = makePortalKey(level.getIdentifier(), tileX, tileY);
        if (portals.remove(key) != null) {
            refreshAllLoadedPortals(level.getServer());
        }
    }

    public PortalRecord getPortal(LevelIdentifier levelIdentifier, int tileX, int tileY) {
        if (levelIdentifier == null) {
            return null;
        }
        return portals.get(makePortalKey(levelIdentifier, tileX, tileY));
    }

    public void renamePortal(Level level, int tileX, int tileY, String newName) {
        if (level == null || !level.isServer()) {
            return;
        }
        PortalRecord rec = getPortal(level.getIdentifier(), tileX, tileY);
        if (rec != null) {
            String sanitized = sanitizePortalName(newName);
            if (!sanitized.equals(rec.portalName)) {
                rec.portalName = sanitized;
                rec.namedSequence = sanitized.isEmpty() ? 0L : ++this.nextNamedSequence;
            }
            refreshAllLoadedPortals(level.getServer());
        }
    }

    public boolean canClientUsePortal(PortalRecord rec, ServerClient client) {
        if (rec == null || client == null) {
            return false;
        }
        if (MODE_GLOBAL.equals(portalMode)) {
            return true;
        }
        if (MODE_TEAM.equals(portalMode)) {
            if (rec.ownerAuth == client.authentication) {
                return true;
            }
            return rec.teamID != -1 && client.isSameTeam(rec.teamID);
        }
        // MODE_PERSONAL
        if (rec.ownerAuth == client.authentication) {
            return true;
        }
        return personalPublicAuths.contains(rec.ownerAuth);
    }

    private boolean isSamePairingScope(PortalRecord a, PortalRecord b) {
        if (MODE_TEAM.equals(portalMode)) {
            if (a.teamID != -1 || b.teamID != -1) {
                return a.teamID == b.teamID && a.teamID != -1;
            }
            return a.ownerAuth == b.ownerAuth;
        }
        return true;
    }

    private List<PortalRecord> getSortedMatchingPortals(PortalRecord self) {
        List<PortalRecord> matches = new ArrayList<>();
        if (self == null || self.portalName == null || self.portalName.isEmpty()) {
            return matches;
        }
        // Strict case-sensitive match ("b" != "B")
        for (PortalRecord rec : portals.values()) {
            if (rec.portalName != null
                    && !rec.portalName.isEmpty()
                    && rec.portalName.equals(self.portalName)
                    && isSamePairingScope(self, rec)) {
                matches.add(rec);
            }
        }
        // First 2 named portals win the 1-to-1 pair; 3rd+ stay disconnected until one of the first 2 is broken/renamed
        matches.sort(Comparator.comparingLong((PortalRecord r) -> r.namedSequence).thenComparing(r -> r.key));
        return matches;
    }

    public PortalLinkStatus getLinkStatus(Level level, PortalRecord self) {
        if (self == null || self.portalName == null || self.portalName.isEmpty()) {
            return PortalLinkStatus.UNNAMED;
        }
        if (level != null && level.isIncursionLevel) {
            return PortalLinkStatus.INCURSION_BLOCKED;
        }
        if (level != null && level.isServer()) {
            pruneGhostPortalsInLoadedLevels(level.getServer());
        }
        List<PortalRecord> matches = getSortedMatchingPortals(self);
        if (matches.size() < 2) {
            return PortalLinkStatus.UNPAIRED;
        }

        PortalRecord first = matches.get(0);
        PortalRecord second = matches.get(1);
        if (!self.key.equals(first.key) && !self.key.equals(second.key)) {
            return PortalLinkStatus.DUPLICATE_CONFLICT;
        }

        PortalRecord partner = self.key.equals(first.key) ? second : first;
        if (level != null) {
            SettlementsWorldData settlementsData = SettlementsWorldData.getSettlementsData(level);
            if (settlementsData != null) {
                int settleA = settlementsData.getSettlementUniqueIDAtTile(self.levelIdentifier, self.tileX, self.tileY);
                int settleB = settlementsData.getSettlementUniqueIDAtTile(partner.levelIdentifier, partner.tileX, partner.tileY);
                if (settleA != 0 && settleA == settleB) {
                    return PortalLinkStatus.SAME_SETTLEMENT_BLOCKED;
                }
            }
        }
        return PortalLinkStatus.LINKED;
    }

    public PortalRecord findPairedPartner(Level level, PortalRecord self) {
        if (self == null || self.portalName == null || self.portalName.isEmpty()) {
            return null;
        }
        if (getLinkStatus(level, self) != PortalLinkStatus.LINKED) {
            return null;
        }
        List<PortalRecord> matches = getSortedMatchingPortals(self);
        if (matches.size() < 2) {
            return null;
        }
        PortalRecord first = matches.get(0);
        PortalRecord second = matches.get(1);
        if (self.key.equals(first.key)) {
            return second;
        }
        if (self.key.equals(second.key)) {
            return first;
        }
        return null;
    }

    public boolean isPlayerOnPortalCooldown(long auth) {
        Long until = portalTeleportCooldowns.get(auth);
        return until != null && System.currentTimeMillis() < until;
    }

    public void setPlayerPortalCooldown(long auth) {
        portalTeleportCooldowns.put(auth, System.currentTimeMillis() + PORTAL_COOLDOWN_MS);
    }

    public boolean teleportThroughPortal(Level sourceLevel, ServerClient client, PortalRecord source, boolean isWalkThrough) {
        if (sourceLevel == null || !sourceLevel.isServer() || client == null || client.playerMob == null || source == null) {
            return false;
        }
        if (isWalkThrough && isPlayerOnPortalCooldown(client.authentication)) {
            return false;
        }
        if (sourceLevel.isIncursionLevel) {
            if (!isWalkThrough) {
                client.sendChatMessage(new LocalMessage("waystonerework", "incursionblocked"));
            }
            return false;
        }
        if (!canClientUsePortal(source, client)) {
            if (!isWalkThrough) {
                client.sendChatMessage(new LocalMessage("waystonerework", "nopermission"));
            } else {
                setPlayerPortalCooldown(client.authentication);
                client.sendChatMessage(new LocalMessage("waystonerework", "nopermission"));
            }
            return false;
        }

        PortalLinkStatus status = getLinkStatus(sourceLevel, source);
        if (status != PortalLinkStatus.LINKED) {
            if (!isWalkThrough) {
                if (status == PortalLinkStatus.SAME_SETTLEMENT_BLOCKED) {
                    client.sendChatMessage(new LocalMessage("waystonerework", "settlementlimit"));
                } else {
                    client.sendChatMessage(new LocalMessage("ui", "portalnotlinked"));
                }
            }
            return false;
        }

        PortalRecord partner = findPairedPartner(sourceLevel, source);
        if (partner == null) {
            return false;
        }

        // Apply cooldown immediately to prevent double triggers during level load
        setPlayerPortalCooldown(client.authentication);

        final LevelIdentifier targetLevelId = partner.levelIdentifier;
        final int targetTileX = partner.tileX;
        final int targetTileY = partner.tileY;
        final boolean targetIsGlobalstone = partner.isGlobalstone;

        sourceLevel.entityManager.events.addHidden(new TeleportEvent(
                client,
                0,
                targetLevelId,
                0f,
                null,
                targetLevel -> {
                    if (targetLevel == null || targetLevel.isIncursionLevel) {
                        client.sendChatMessage(new LocalMessage("waystonerework", "incursionblocked"));
                        return new TeleportResult(false, null);
                    }
                    // CRITICAL: Force-load the destination region before inspecting the portal object!
                    targetLevel.regionManager.ensureTileIsLoaded(targetTileX, targetTileY);
                    GameObject obj = targetLevel.getObject(targetTileX, targetTileY);
                    if (!(obj instanceof ValheimPortalObject) && !(obj instanceof GlobalstoneObject)) {
                        WaystoneNetworkWorldData data = WaystoneNetworkWorldData.getData(targetLevel);
                        if (data != null) {
                            data.unregisterPortal(targetLevel, targetTileX, targetTileY);
                        }
                        client.sendChatMessage(new LocalMessage("ui", "portalnotlinked"));
                        return new TeleportResult(false, null);
                    }

                    Point spawnPos;
                    if (!targetIsGlobalstone) {
                        // Valheim portal (4x1): try stepping cleanly in front of center (y+1), else center walkable tiles
                        Point front = Waystone.findTeleportLocation(targetLevel, targetTileX + 1, targetTileY + 1, client.playerMob);
                        if (front != null) {
                            spawnPos = front;
                        } else {
                            spawnPos = new Point((targetTileX + 2) * 32, targetTileY * 32 + 16);
                        }
                    } else {
                        spawnPos = Waystone.findTeleportLocation(targetLevel, targetTileX, targetTileY, client.playerMob);
                        if (spawnPos == null) {
                            spawnPos = new Point((targetTileX + 1) * 32, (targetTileY + 1) * 32 + 16);
                        }
                    }

                    WaystoneNetworkWorldData data = WaystoneNetworkWorldData.getData(targetLevel);
                    if (data != null) {
                        data.setPlayerPortalCooldown(client.authentication);
                    }
                    client.closeContainer(true);
                    return new TeleportResult(true, spawnPos);
                }
        ));
        return true;
    }

    /**
     * Removes any stale/ghost portal records whose tile is currently loaded on the server
     * but no longer contains a ValheimPortalObject or GlobalstoneObject.
     */
    public void pruneGhostPortalsInLoadedLevels(Server server) {
        if (server == null || server.world == null || server.world.levelManager == null) {
            return;
        }
        Iterator<Map.Entry<String, PortalRecord>> it = portals.entrySet().iterator();
        while (it.hasNext()) {
            PortalRecord rec = it.next().getValue();
            if (server.world.levelManager.isLoaded(rec.levelIdentifier)) {
                Level loadedLevel = server.world.levelManager.getLevel(rec.levelIdentifier);
                if (loadedLevel != null && loadedLevel.regionManager.isTileLoaded(rec.tileX, rec.tileY)) {
                    GameObject obj = loadedLevel.getObject(rec.tileX, rec.tileY);
                    if (!(obj instanceof ValheimPortalObject) && !(obj instanceof GlobalstoneObject)) {
                        it.remove();
                    }
                }
            }
        }
    }

    /**
     * Syncs all loaded GlobalPortalObjectEntities across all loaded server levels so
     * visual pairing/proximity state updates immediately when portals are renamed/placed/removed.
     */
    public void refreshAllLoadedPortals(Server server) {
        if (server == null || server.world == null || server.world.levelManager == null) {
            return;
        }
        pruneGhostPortalsInLoadedLevels(server);
        for (Level loadedLevel : server.world.levelManager.getLoadedLevels()) {
            if (loadedLevel == null) {
                continue;
            }
            for (PortalRecord rec : portals.values()) {
                if (rec.levelIdentifier.equals(loadedLevel.getIdentifier())) {
                    ObjectEntity oe = loadedLevel.entityManager.getObjectEntity(rec.tileX, rec.tileY);
                    if (oe instanceof GlobalPortalObjectEntity) {
                        ((GlobalPortalObjectEntity) oe).syncFromNetwork();
                    }
                }
            }
        }
    }
}
