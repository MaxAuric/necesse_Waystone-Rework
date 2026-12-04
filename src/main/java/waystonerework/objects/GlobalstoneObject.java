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
 * 2x1 multi-tile Necesse-style Globalstone pillar (~4 tiles tall visually, 64x128 per frame).
 * - Both base tiles have solid collision.
 * - Uses a 4-frame vertical spritesheet (64x512 -> 4 frames of 64x128).
 * - Mining either tile drops exactly 1 "globalstone" item on the ground.
 */
public class GlobalstoneObject extends GameObject {

    public static final String MASTER_ID = "globalstone";
    private static final int FRAME_HEIGHT = 128;

    protected final int partIndex;
    protected int[] multiTileIDs;
    protected GameTexture texture;

    protected GlobalstoneObject(int partIndex) {
        super(new Rectangle(4, 8, 24, 20));
        this.partIndex = partIndex;
        this.mapColor = new Color(210, 198, 150);
        this.toolType = ToolType.PICKAXE;
        this.objectHealth = 120;
        this.isLightTransparent = true;
        this.hoverHitbox = new Rectangle(0, -96, 32, 128);
    }

    public static int[] registerGlobalstone() {
        GlobalstoneObject p0 = new GlobalstoneObject(0);
        GlobalstoneObject p1 = new GlobalstoneObject(1);

        int id0 = ObjectRegistry.registerObject(MASTER_ID, p0, 200f, true);
        int id1 = ObjectRegistry.registerObject(MASTER_ID + "2", p1, 0f, false);

        int[] ids = new int[] { id0, id1 };
        p0.multiTileIDs = ids;
        p1.multiTileIDs = ids;
        return ids;
    }

    @Override
    public void loadTextures() {
        super.loadTextures();
        this.texture = GameTexture.fromFile("objects/" + MASTER_ID);
    }

    @Override
    public MultiTile getMultiTile(int rotation) {
        return new StaticMultiTile(partIndex, 0, 2, 1, partIndex == 0, multiTileIDs);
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
        // Phase 2: Base frame 0 (unlit runes). Phase 4 will drive frames 0..3 by proximity & link state.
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
