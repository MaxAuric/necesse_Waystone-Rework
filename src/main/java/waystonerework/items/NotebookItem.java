package waystonerework.items;

import necesse.engine.localization.Localization;
import necesse.engine.network.Packet;
import necesse.engine.network.gameNetworkData.GNDItemMap;
import necesse.engine.network.packet.PacketOpenContainer;
import necesse.engine.network.server.ServerClient;
import necesse.engine.registries.ContainerRegistry;
import necesse.engine.util.GameBlackboard;
import necesse.engine.util.GameRandom;
import necesse.entity.mobs.PlayerMob;
import necesse.entity.mobs.itemAttacker.ItemAttackSlot;
import necesse.entity.mobs.itemAttacker.ItemAttackerMob;
import necesse.gfx.gameTooltips.ListGameTooltips;
import necesse.inventory.InventoryItem;
import necesse.inventory.item.Item;
import necesse.level.maps.Level;
import waystonerework.WaystoneReworkMod;
import waystonerework.containers.NotebookContainer;

/**
 * Editable Minecraft-style Notebook item crafted from 1 base Book.
 * Uses Necesse's native left-click item-use flow (onAttack) so it never conflicts with
 * right-click world interactions (doors, chests, graves, homestones, portals).
 * Stores title (max 40 chars) and up to 15 pages (~600 chars/page) in GNDData with a unique bookID.
 */
public class NotebookItem extends Item {

    public static final String ITEM_ID = "waystonenotebook";
    public static final int MAX_TITLE_LENGTH = 20;
    public static final int MAX_PAGES = 10;
    public static final int MAX_PAGE_CHARS = 600;

    public static final String GND_BOOK_ID = "bookID";
    public static final String GND_TITLE = "bookTitle";
    public static final String GND_PAGE_PREFIX = "bookPage";

    public NotebookItem() {
        super(1);
        this.rarity = Rarity.COMMON;
        this.attackAnimTime.setBaseValue(250);
    }

    public static int ensureBookID(InventoryItem item) {
        GNDItemMap gnd = item.getGndData();
        int id = gnd.getInt(GND_BOOK_ID);
        if (id == 0) {
            do {
                id = GameRandom.globalRandom.nextInt();
            } while (id == 0);
            gnd.setInt(GND_BOOK_ID, id);
        }
        return id;
    }

    public static String getTitle(InventoryItem item) {
        if (item == null) {
            return "";
        }
        String t = item.getGndData().getString(GND_TITLE);
        return t != null ? t : "";
    }

    public static String[] getPages(InventoryItem item) {
        String[] pages = new String[MAX_PAGES];
        GNDItemMap gnd = item != null ? item.getGndData() : null;
        for (int i = 0; i < MAX_PAGES; i++) {
            String p = gnd != null ? gnd.getString(GND_PAGE_PREFIX + i) : null;
            pages[i] = p != null ? p : "";
        }
        return pages;
    }

    public static void writeBookData(InventoryItem item, String title, String[] pages) {
        if (item == null) {
            return;
        }
        GNDItemMap gnd = item.getGndData();
        String safeTitle = clamp(title, MAX_TITLE_LENGTH);
        gnd.setString(GND_TITLE, safeTitle);
        for (int i = 0; i < MAX_PAGES; i++) {
            String text = (pages != null && i < pages.length) ? clamp(pages[i], MAX_PAGE_CHARS) : "";
            gnd.setString(GND_PAGE_PREFIX + i, text);
        }
    }

    public static String clamp(String s, int max) {
        if (s == null) {
            return "";
        }
        if (s.length() > max) {
            return s.substring(0, max);
        }
        return s;
    }

    @Override
    public InventoryItem onAttack(
            Level level,
            int x,
            int y,
            ItemAttackerMob attackerMob,
            int attackHeight,
            InventoryItem item,
            ItemAttackSlot slot,
            int animAttack,
            int seed,
            GNDItemMap mapContent
    ) {
        if (level != null && level.isServer() && attackerMob instanceof PlayerMob) {
            PlayerMob player = (PlayerMob) attackerMob;
            if (player.isServerClient()) {
                ServerClient client = player.getServerClient();
                ensureBookID(item);
                if (slot != null) {
                    slot.markDirty();
                }
                Packet content = NotebookContainer.getContainerContent(item);
                PacketOpenContainer packet = new PacketOpenContainer(WaystoneReworkMod.NOTEBOOK_CONTAINER, content);
                ContainerRegistry.openAndSendContainer(client, packet);
            }
        }
        return item;
    }

    @Override
    public ListGameTooltips getTooltips(InventoryItem item, PlayerMob perspective, GameBlackboard blackboard) {
        ListGameTooltips tooltips = super.getTooltips(item, perspective, blackboard);
        String title = getTitle(item);
        if (!title.isEmpty()) {
            tooltips.add("\"" + title + "\"");
        }
        tooltips.add(Localization.translate("itemtooltip", "notebookusetip"));
        return tooltips;
    }
}
