package waystonerework.objects;

import necesse.engine.gameLoop.tickManager.TickManager;
import necesse.engine.network.PacketReader;
import necesse.engine.network.PacketWriter;
import necesse.engine.network.client.Client;
import necesse.engine.network.server.ServerClient;
import necesse.engine.save.LoadData;
import necesse.engine.save.SaveData;
import necesse.entity.mobs.PlayerMob;
import necesse.entity.objectEntity.ObjectEntity;
import necesse.gfx.gameTexture.GameTexture;
import necesse.gfx.gameTooltips.GameTooltips;
import necesse.gfx.gameTooltips.StringTooltips;
import necesse.level.maps.Level;
import waystonerework.world.WaystoneNetworkWorldData;

import java.awt.Rectangle;

/**
 * Shared ObjectEntity attached to the master tile (partIndex == 0) of both
 * ValheimPortalObject (4x1) and GlobalstoneObject (2x1).
 * - Syncs portalName and isPaired from server to clients.
 * - Drives 4-frame proximity animation (0..3) when linked and any player is within <= 4 tiles.
 * - For Valheim Portal, triggers walk-through teleport when a player walks into the 2 center tiles.
 */
public class GlobalPortalObjectEntity extends ObjectEntity {

    public static final float PROXIMITY_RADIUS_PX = 4.0f * 32.0f; // 4 tiles = 128 px
    private static final long FRAME_STEP_MS = 110L;

    private static GameTexture portalMapIcon;
    private static GameTexture globalstoneMapIcon;

    public final boolean isGlobalstone;

    private String portalName = "";
    private boolean isPaired = false;
    private long ownerAuth = -1L;
    private String ownerName = "";
    private int teamID = -1;

    // Client-side smooth 4-frame animation state (0 = off, 1..2 = transitioning, 3 = fully active)
    private int animFrame = 0;
    private long lastFrameStepTime = 0L;
    private int serverSyncCounter = 0;

    public GlobalPortalObjectEntity(Level level, int tileX, int tileY, boolean isGlobalstone) {
        super(level, isGlobalstone ? "globalstone" : "valheimportal", tileX, tileY);
        this.isGlobalstone = isGlobalstone;
    }

    public String getPortalName() {
        return portalName;
    }

    public boolean isPaired() {
        return isPaired;
    }

    public long getOwnerAuth() {
        return ownerAuth;
    }

    public String getOwnerName() {
        return ownerName;
    }

    public int getTeamID() {
        return teamID;
    }

    public int getAnimFrame() {
        return animFrame;
    }

    public float getCenterX() {
        // 4x1 portal center is +64px from master tileX; 2x1 globalstone center is +32px
        return this.tileX * 32.0f + (this.isGlobalstone ? 32.0f : 64.0f);
    }

    public float getCenterY() {
        return this.tileY * 32.0f + 16.0f;
    }

    public void setOwnerInfo(long ownerAuth, String ownerName, int teamID) {
        this.ownerAuth = ownerAuth;
        this.ownerName = ownerName != null ? ownerName : "";
        this.teamID = teamID;
    }

    public void setPortalNameFromServer(String newName) {
        if (!this.isServer()) {
            return;
        }
        String sanitized = WaystoneNetworkWorldData.sanitizePortalName(newName);
        this.portalName = sanitized;
        WaystoneNetworkWorldData network = WaystoneNetworkWorldData.getData(this.getLevel());
        if (network != null) {
            if (network.getPortal(this.getLevel().getIdentifier(), this.tileX, this.tileY) == null) {
                network.registerPortal(this.getLevel(), this.tileX, this.tileY, this.isGlobalstone,
                        this.ownerAuth, this.ownerName, this.teamID, sanitized);
            } else {
                network.renamePortal(this.getLevel(), this.tileX, this.tileY, sanitized);
            }
        }
        syncFromNetwork();
        // Always mark dirty after an explicit rename so clients immediately receive the new hover tooltip name
        this.markDirty();
    }

    /**
     * Pulls the latest name & pairing state from WaystoneNetworkWorldData and marks dirty if changed.
     */
    public void syncFromNetwork() {
        if (!this.isServer() || this.getLevel() == null) {
            return;
        }
        WaystoneNetworkWorldData network = WaystoneNetworkWorldData.getData(this.getLevel());
        if (network == null) {
            return;
        }
        WaystoneNetworkWorldData.PortalRecord rec = network.getPortal(this.getLevel().getIdentifier(), this.tileX, this.tileY);
        if (rec == null) {
            // Self-heal if loaded from save before WorldData had it
            rec = network.registerPortal(this.getLevel(), this.tileX, this.tileY, this.isGlobalstone,
                    this.ownerAuth, this.ownerName, this.teamID, this.portalName);
        }
        if (rec == null) {
            return;
        }
        boolean pairedNow = (network.getLinkStatus(this.getLevel(), rec) == WaystoneNetworkWorldData.PortalLinkStatus.LINKED);
        boolean changed = !rec.portalName.equals(this.portalName) || pairedNow != this.isPaired;
        this.portalName = rec.portalName;
        this.isPaired = pairedNow;
        this.ownerAuth = rec.ownerAuth;
        this.ownerName = rec.ownerName;
        this.teamID = rec.teamID;
        if (changed) {
            this.markDirty();
        }
    }

    @Override
    public void setupContentPacket(PacketWriter writer) {
        super.setupContentPacket(writer);
        writer.putNextString(this.portalName != null ? this.portalName : "");
        writer.putNextBoolean(this.isPaired);
    }

    @Override
    public void applyContentPacket(PacketReader reader) {
        super.applyContentPacket(reader);
        this.portalName = reader.getNextString();
        this.isPaired = reader.getNextBoolean();
    }

    @Override
    public void addSaveData(SaveData save) {
        super.addSaveData(save);
        save.addSafeString("portalName", this.portalName != null ? this.portalName : "");
        save.addLong("ownerAuth", this.ownerAuth);
        save.addSafeString("ownerName", this.ownerName != null ? this.ownerName : "");
        save.addInt("teamID", this.teamID);
    }

    @Override
    public void applyLoadData(LoadData save) {
        super.applyLoadData(save);
        this.portalName = WaystoneNetworkWorldData.sanitizePortalName(save.getSafeString("portalName", "", false));
        this.ownerAuth = save.getLong("ownerAuth", -1L, false);
        this.ownerName = save.getSafeString("ownerName", "", false);
        this.teamID = save.getInt("teamID", -1, false);
    }

    @Override
    public void init() {
        super.init();
        if (this.isServer()) {
            syncFromNetwork();
        }
    }

    @Override
    public void clientTick() {
        super.clientTick();
        boolean shouldBeLit = this.isPaired && hasNearbyPlayer();
        long now = System.currentTimeMillis();
        if (now - this.lastFrameStepTime >= FRAME_STEP_MS) {
            if (shouldBeLit) {
                if (this.animFrame < 3) {
                    this.animFrame++;
                    this.lastFrameStepTime = now;
                } else if (!this.isGlobalstone) {
                    // Valheim Portal: continuous circular vortex spin loop across frames 3 -> 4 -> 5 -> 3
                    this.animFrame = (this.animFrame >= 5) ? 3 : (this.animFrame + 1);
                    this.lastFrameStepTime = now;
                }
            } else if (this.animFrame > 0) {
                // Smooth close ramp-down
                if (this.animFrame > 3) {
                    this.animFrame = 3;
                } else {
                    this.animFrame--;
                }
                this.lastFrameStepTime = now;
            }
        }
    }

    @Override
    public void serverTick() {
        super.serverTick();
        // Periodic sync every ~20 ticks (1s) to stay consistent with settlement changes / world loads
        if (++this.serverSyncCounter >= 20) {
            this.serverSyncCounter = 0;
            syncFromNetwork();
        }

        // Valheim Portal walk-through teleportation through the 2 center walkable tiles
        if (!this.isGlobalstone && this.isPaired && this.getLevel() != null) {
            float minX = (this.tileX + 1) * 32.0f + 4.0f;
            float maxX = (this.tileX + 3) * 32.0f - 4.0f;
            float minY = this.tileY * 32.0f + 2.0f;
            float maxY = (this.tileY + 1) * 32.0f - 2.0f;

            WaystoneNetworkWorldData network = WaystoneNetworkWorldData.getData(this.getLevel());
            if (network == null) {
                return;
            }
            WaystoneNetworkWorldData.PortalRecord rec = network.getPortal(this.getLevel().getIdentifier(), this.tileX, this.tileY);
            if (rec == null) {
                return;
            }

            for (PlayerMob p : this.getLevel().entityManager.players.getInRegionByTileRange(this.tileX + 1, this.tileY, 4)) {
                if (p == null || p.removed() || !p.isServerClient()) {
                    continue;
                }
                if (p.x >= minX && p.x <= maxX && p.y >= minY && p.y <= maxY) {
                    ServerClient sc = p.getServerClient();
                    if (sc != null && !network.isPlayerOnPortalCooldown(sc.authentication)) {
                        network.teleportThroughPortal(this.getLevel(), sc, rec, true);
                    }
                }
            }
        }
    }

    private boolean hasNearbyPlayer() {
        Level level = this.getLevel();
        if (level == null) {
            return false;
        }
        float cx = getCenterX();
        float cy = getCenterY();
        float rSq = PROXIMITY_RADIUS_PX * PROXIMITY_RADIUS_PX;
        for (PlayerMob player : level.entityManager.players.getInRegionByTileRange(this.tileX + 1, this.tileY, 6)) {
            if (player == null || player.removed()) {
                continue;
            }
            float dx = player.x - cx;
            float dy = player.y - cy;
            if (dx * dx + dy * dy <= rSq) {
                return true;
            }
        }
        return false;
    }

    private GameTexture getMapIconTexture() {
        if (this.isGlobalstone) {
            if (globalstoneMapIcon == null) {
                globalstoneMapIcon = GameTexture.fromFile("items/" + GlobalstoneObject.MASTER_ID);
            }
            return globalstoneMapIcon;
        } else {
            if (portalMapIcon == null) {
                portalMapIcon = GameTexture.fromFile("items/" + ValheimPortalObject.MASTER_ID);
            }
            return portalMapIcon;
        }
    }

    @Override
    public boolean shouldDrawOnMap() {
        return true;
    }

    @Override
    public Rectangle drawOnMapBox(double tileScale, boolean isMinimap) {
        return new Rectangle(-14, -14, 28, 28);
    }

    @Override
    public void drawOnMap(TickManager tickManager, Client client, int x, int y, double tileScale, Rectangle drawBounds, boolean isMinimap) {
        GameTexture icon = getMapIconTexture();
        if (icon != null) {
            icon.initDraw().size(28, 28).draw(x - 14, y - 14);
        }
    }

    @Override
    public GameTooltips getMapTooltips() {
        if (this.portalName != null && !this.portalName.isEmpty()) {
            return new StringTooltips(this.portalName);
        }
        return new StringTooltips(this.getObject().getDisplayName());
    }
}
