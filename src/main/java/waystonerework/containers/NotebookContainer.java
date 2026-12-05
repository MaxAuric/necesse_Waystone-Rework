package waystonerework.containers;

import necesse.engine.localization.message.LocalMessage;
import necesse.engine.network.NetworkClient;
import necesse.engine.network.Packet;
import necesse.engine.network.PacketReader;
import necesse.engine.network.PacketWriter;
import necesse.engine.network.server.ServerClient;
import necesse.inventory.Inventory;
import necesse.inventory.InventoryItem;
import necesse.inventory.container.Container;
import necesse.inventory.container.customAction.ContainerCustomAction;
import waystonerework.items.NotebookItem;

/**
 * Container for the editable multipage Notebook.
 * Validates the unique bookID in the player's inventory on the server before saving
 * so dropping, moving, or dying while the book is open can never overwrite another slot.
 */
public class NotebookContainer extends Container {

    public final int bookID;
    public String title;
    public final String[] pages = new String[NotebookItem.MAX_PAGES];

    public final SaveBookCustomAction saveBook;

    public NotebookContainer(NetworkClient client, int uniqueSeed, Packet content) {
        super(client, uniqueSeed);

        PacketReader reader = new PacketReader(content);
        this.bookID = reader.getNextInt();
        this.title = reader.getNextString();
        int pageCount = Math.min(NotebookItem.MAX_PAGES, reader.getNextByteUnsigned());
        for (int i = 0; i < NotebookItem.MAX_PAGES; i++) {
            this.pages[i] = i < pageCount ? reader.getNextString() : "";
        }

        this.saveBook = this.registerAction(new SaveBookCustomAction(client));
    }

    public class SaveBookCustomAction extends ContainerCustomAction {
        private final NetworkClient client;

        public SaveBookCustomAction(NetworkClient client) {
            this.client = client;
        }

        public void runAndSend(String newTitle, String[] newPages) {
            Packet packet = new Packet();
            PacketWriter writer = new PacketWriter(packet);
            writer.putNextString(NotebookItem.clamp(newTitle, NotebookItem.MAX_TITLE_LENGTH));
            writer.putNextByteUnsigned(NotebookItem.MAX_PAGES);
            for (int i = 0; i < NotebookItem.MAX_PAGES; i++) {
                String p = (newPages != null && i < newPages.length) ? newPages[i] : "";
                writer.putNextString(NotebookItem.clamp(p, NotebookItem.MAX_PAGE_CHARS));
            }
            this.runAndSendAction(packet);
        }

        @Override
        public void executePacket(PacketReader reader) {
            String newTitle = NotebookItem.clamp(reader.getNextString(), NotebookItem.MAX_TITLE_LENGTH);
            int count = Math.min(NotebookItem.MAX_PAGES, reader.getNextByteUnsigned());
            String[] newPages = new String[NotebookItem.MAX_PAGES];
            for (int i = 0; i < NotebookItem.MAX_PAGES; i++) {
                newPages[i] = i < count ? NotebookItem.clamp(reader.getNextString(), NotebookItem.MAX_PAGE_CHARS) : "";
            }

            if (this.client.isServer()) {
                ServerClient sc = this.client.getServerClient();
                if (saveToMatchingBook(sc, newTitle, newPages)) {
                    sc.sendChatMessage(new LocalMessage("ui", "notebooksaved"));
                } else {
                    sc.sendChatMessage(new LocalMessage("ui", "notebookmissing"));
                }
                sc.closeContainer(true);
            }
        }
    }

    private boolean saveToMatchingBook(ServerClient sc, String newTitle, String[] newPages) {
        if (sc == null || sc.playerMob == null || this.bookID == 0) {
            return false;
        }
        // Check main inventory
        Inventory main = sc.playerMob.getInv().main;
        if (trySaveInInventory(main, newTitle, newPages)) {
            return true;
        }
        // Check drag slot
        Inventory drag = sc.playerMob.getInv().drag;
        return trySaveInInventory(drag, newTitle, newPages);
    }

    private boolean trySaveInInventory(Inventory inv, String newTitle, String[] newPages) {
        if (inv == null) {
            return false;
        }
        for (int i = 0; i < inv.getSize(); i++) {
            InventoryItem item = inv.getItem(i);
            if (item != null
                    && item.item instanceof NotebookItem
                    && item.getGndData().getInt(NotebookItem.GND_BOOK_ID) == this.bookID) {
                NotebookItem.writeBookData(item, newTitle, newPages);
                inv.markDirty(i);
                return true;
            }
        }
        return false;
    }

    public static Packet getContainerContent(InventoryItem item) {
        Packet packet = new Packet();
        PacketWriter writer = new PacketWriter(packet);

        int id = NotebookItem.ensureBookID(item);
        String title = NotebookItem.getTitle(item);
        String[] pages = NotebookItem.getPages(item);

        writer.putNextInt(id);
        writer.putNextString(title);
        writer.putNextByteUnsigned(NotebookItem.MAX_PAGES);
        for (int i = 0; i < NotebookItem.MAX_PAGES; i++) {
            writer.putNextString(pages[i]);
        }
        return packet;
    }
}
