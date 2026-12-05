package waystonerework.objects;

import necesse.engine.gameLoop.tickManager.TickManager;
import necesse.engine.localization.Localization;
import necesse.engine.network.Packet;
import necesse.engine.network.packet.PacketOpenContainer;
import necesse.engine.network.server.ServerClient;
import necesse.engine.registries.ContainerRegistry;
import necesse.engine.registries.ObjectRegistry;
import necesse.entity.mobs.Attacker;
import necesse.entity.mobs.PlayerMob;
import necesse.entity.objectEntity.ObjectEntity;
import necesse.entity.pickup.ItemPickupEntity;
import necesse.gfx.camera.GameCamera;
import necesse.gfx.drawOptions.texture.TextureDrawOptions;
import necesse.gfx.drawables.LevelSortedDrawable;
import necesse.gfx.drawables.OrderableDrawables;
import necesse.gfx.gameTexture.GameTexture;
import necesse.gfx.gameTooltips.GameTooltipManager;
import necesse.gfx.gameTooltips.StringTooltips;
import necesse.gfx.gameTooltips.TooltipLocation;
import necesse.inventory.item.Item;
import necesse.inventory.item.toolItem.ToolType;
import necesse.inventory.lootTable.LootTable;
import necesse.inventory.lootTable.lootItem.LootItem;
import necesse.level.gameObject.GameObject;
import necesse.level.maps.Level;
import necesse.level.maps.light.GameLight;
import necesse.level.maps.multiTile.MultiTile;
import necesse.level.maps.multiTile.StaticMultiTile;
import waystonerework.WaystoneReworkMod;
import waystonerework.containers.PortalMenuContainer;
import waystonerework.items.CustomIconObjectItem;
import waystonerework.world.WaystoneNetworkWorldData;

import java.awt.Color;
import java.awt.Point;
import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.List;

/**
 * 4x1 multi-tile Valheim-style Runic Portal.
 * - Outer 2 tiles (index 0 and 3) have solid stone pillar collision.
 * - Center 2 tiles (index 1 and 2) are walkable so players can walk straight through.
 * - 4-frame vertical spritesheet (128x384 -> 4 frames of 128x96) driven by proximity (<= 4 tiles) & link state.
 * - Hovering at distance displays only the portal name.
 * - Right-clicking opens the minimal portal naming UI.
 */
public class ValheimPortalObject extends GameObject {

    public static final String MASTER_ID = "valheimportal";
    private static final int FRAME_HEIGHT = 96;

    protected final int partIndex;
    protected int[] multiTileIDs;
    protected GameTexture texture;

    protected ValheimPortalObject(int partIndex) {
        super(partIndex == 0 || partIndex == 3
                ? new Rectangle(4, 10, 24, 18)
                : new Rectangle(0, 0, 0, 0));
        this.partIndex = partIndex;
        this.mapColor = new Color(130, 82, 185);
        this.toolType = ToolType.PICKAXE;
        this.objectHealth = 120;
        this.isLightTransparent = true;
        this.hoverHitbox = new Rectangle(0, -64, 32, 96);
    }

    public static int[] registerPortal() {
        ValheimPortalObject p0 = new ValheimPortalObject(0);
        ValheimPortalObject p1 = new ValheimPortalObject(1);
        ValheimPortalObject p2 = new ValheimPortalObject(2);
        ValheimPortalObject p3 = new ValheimPortalObject(3);

        int id0 = ObjectRegistry.registerObject(MASTER_ID, p0, 200f, true);
        int id1 = ObjectRegistry.registerObject(MASTER_ID + "2", p1, 0f, false);
        int id2 = ObjectRegistry.registerObject(MASTER_ID + "3", p2, 0f, false);
        int id3 = ObjectRegistry.registerObject(MASTER_ID + "4", p3, 0f, false);

        int[] ids = new int[] { id0, id1, id2, id3 };
        p0.multiTileIDs = ids;
        p1.multiTileIDs = ids;
        p2.multiTileIDs = ids;
        p3.multiTileIDs = ids;
        return ids;
    }

    @Override
    public void loadTextures() {
        super.loadTextures();
        this.texture = GameTexture.fromFile("objects/" + MASTER_ID);
    }

    @Override
    public MultiTile getMultiTile(int rotation) {
        return new StaticMultiTile(partIndex, 0, 4, 1, partIndex == 0, multiTileIDs);
    }

    @Override
    public String canPlace(Level level, int layerID, int x, int y, int rotation, boolean byPlayer, boolean ignoreOtherLayers) {
        String err = super.canPlace(level, layerID, x, y, rotation, byPlayer, ignoreOtherLayers);
        if (err != null) {
            return err;
        }
        if (level != null && level.isIncursionLevel) {
            return "incursionblocked";
        }
        return null;
    }

    @Override
    public Item generateNewObjectItem() {
        if (partIndex == 0) {
            return new CustomIconObjectItem(this, MASTER_ID);
        }
        return super.generateNewObjectItem();
    }

    @Override
    public ObjectEntity getNewObjectEntity(Level level, int x, int y) {
        if (partIndex == 0) {
            return new GlobalPortalObjectEntity(level, x, y, false);
        }
        return null;
    }

    @Override
    public LootTable getLootTable(Level level, int layerID, int tileX, int tileY) {
        if (partIndex == 0) {
            return new LootTable(new LootItem(MASTER_ID));
        }
        return new LootTable();
    }

    @Override
    public void onDestroyed(Level level, int layerID, int x, int y, Attacker attacker, ServerClient client, ArrayList<ItemPickupEntity> itemsDropped) {
        if (level != null && level.isServer()) {
            Point masterPos = getMultiTile(0).getMasterTilePos(x, y).orElse(new Point(x - partIndex, y));
            WaystoneNetworkWorldData network = WaystoneNetworkWorldData.getData(level);
            if (network != null) {
                network.unregisterPortal(level, masterPos.x, masterPos.y);
            }
        }
        super.onDestroyed(level, layerID, x, y, attacker, client, itemsDropped);
    }

    protected GlobalPortalObjectEntity getMasterEntity(Level level, int tileX, int tileY) {
        if (level == null) {
            return null;
        }
        Point masterPos = getMultiTile(0).getMasterTilePos(tileX, tileY).orElse(new Point(tileX - partIndex, tileY));
        ObjectEntity oe = level.entityManager.getObjectEntity(masterPos.x, masterPos.y);
        return (oe instanceof GlobalPortalObjectEntity) ? (GlobalPortalObjectEntity) oe : null;
    }

    @Override
    public void onMouseHover(Level level, int x, int y, GameCamera camera, PlayerMob perspective, boolean debug) {
        super.onMouseHover(level, x, y, camera, perspective, debug);
        GlobalPortalObjectEntity oe = getMasterEntity(level, x, y);
        if (oe != null && oe.getPortalName() != null && !oe.getPortalName().isEmpty()) {
            GameTooltipManager.addTooltip(new StringTooltips(oe.getPortalName()), TooltipLocation.INTERACT_FOCUS);
        }
    }

    @Override
    public String getInteractTip(Level level, int x, int y, PlayerMob perspective, boolean debug) {
        return Localization.translate("controls", "usetip");
    }

    @Override
    public boolean canInteract(Level level, int x, int y, PlayerMob player) {
        return true;
    }

    @Override
    public void interact(Level level, int x, int y, PlayerMob player) {
        if (level == null || !level.isServer() || player == null || !player.isServerClient()) {
            return;
        }
        GlobalPortalObjectEntity masterOE = getMasterEntity(level, x, y);
        if (masterOE == null) {
            return;
        }
        masterOE.syncFromNetwork();
        ServerClient client = player.getServerClient();
        Packet content = PortalMenuContainer.getContainerContent(level, masterOE, client);
        PacketOpenContainer packet = PacketOpenContainer.ObjectEntity(
                WaystoneReworkMod.PORTAL_MENU_CONTAINER,
                masterOE,
                content
        );
        ContainerRegistry.openAndSendContainer(client, packet);
    }

    protected int getAnimationFrame(Level level, int tileX, int tileY) {
        GlobalPortalObjectEntity oe = getMasterEntity(level, tileX, tileY);
        return oe != null ? oe.getAnimFrame() : 0;
    }

    @Override
    public void addDrawables(
            List<LevelSortedDrawable> list,
            OrderableDrawables tileList,
            Level level,
            int tileX,
            int tileY,
            TickManager tickManager,
            GameCamera camera,
            PlayerMob perspective
    ) {
        if (texture == null) {
            return;
        }
        GameLight light = level.getLightLevel(tileX, tileY);
        int drawX = camera.getTileDrawX(tileX);
        int drawY = camera.getTileDrawY(tileY) - (FRAME_HEIGHT - 32);
        int frame = getAnimationFrame(level, tileX, tileY);

        int srcX0 = partIndex * 32;
        int srcX1 = srcX0 + 32;
        int srcY0 = frame * FRAME_HEIGHT;
        int srcY1 = srcY0 + FRAME_HEIGHT;

        TextureDrawOptions options = texture.initDraw()
                .section(srcX0, srcX1, srcY0, srcY1)
                .light(light)
                .pos(drawX, drawY);

        list.add(new LevelSortedDrawable(this, tileX, tileY) {
            @Override
            public int getSortY() {
                return 20;
            }

            @Override
            public void draw(TickManager tm) {
                options.draw();
            }
        });
    }

    @Override
    public void drawPreview(Level level, int tileX, int tileY, int rotation, float alpha, PlayerMob player, GameCamera camera) {
        if (texture == null) {
            return;
        }
        int drawX = camera.getTileDrawX(tileX);
        int drawY = camera.getTileDrawY(tileY) - (FRAME_HEIGHT - 32);
        int srcX0 = partIndex * 32;
        int srcX1 = srcX0 + 32;

        texture.initDraw()
                .section(srcX0, srcX1, 0, FRAME_HEIGHT)
                .alpha(alpha)
                .draw(drawX, drawY);
    }
}
