package waystonerework.objects;

import necesse.engine.gameLoop.tickManager.TickManager;
import necesse.engine.registries.ObjectRegistry;
import necesse.entity.mobs.PlayerMob;
import necesse.gfx.camera.GameCamera;
import necesse.gfx.drawOptions.texture.TextureDrawOptions;
import necesse.gfx.drawables.LevelSortedDrawable;
import necesse.gfx.drawables.OrderableDrawables;
import necesse.gfx.gameTexture.GameTexture;
import necesse.inventory.item.Item;
import necesse.inventory.item.toolItem.ToolType;
import necesse.inventory.lootTable.LootTable;
import necesse.inventory.lootTable.lootItem.LootItem;
import necesse.level.gameObject.GameObject;
import necesse.level.maps.Level;
import necesse.level.maps.light.GameLight;
import necesse.level.maps.multiTile.MultiTile;
import necesse.level.maps.multiTile.StaticMultiTile;
import waystonerework.items.CustomIconObjectItem;

import java.awt.Color;
import java.awt.Rectangle;
import java.util.List;

/**
 * 4x1 multi-tile Valheim-style Runic Portal.
 * - Outer 2 tiles (index 0 and 3) have solid stone pillar collision.
 * - Center 2 tiles (index 1 and 2) are walkable so players can walk straight through.
 * - Uses a 4-frame vertical spritesheet (128x384 -> 4 frames of 128x96).
 * - Mining any of the 4 tiles drops exactly 1 "valheimportal" item on the ground.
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
    public Item generateNewObjectItem() {
        if (partIndex == 0) {
            return new CustomIconObjectItem(this, MASTER_ID);
        }
        return super.generateNewObjectItem();
    }

    @Override
    public LootTable getLootTable(Level level, int layerID, int tileX, int tileY) {
        if (partIndex == 0) {
            return new LootTable(new LootItem(MASTER_ID));
        }
        return new LootTable();
    }

    protected int getAnimationFrame(Level level, int tileX, int tileY) {
        // Phase 2: Base frame 0 (unlit). Phase 4 will drive frames 0..3 by proximity & link state.
        return 0;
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
