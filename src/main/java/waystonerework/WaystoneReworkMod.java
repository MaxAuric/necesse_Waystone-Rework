package waystonerework;

import necesse.engine.commands.CommandsManager;
import necesse.engine.modLoader.annotations.ModEntry;
import necesse.engine.registries.ContainerRegistry;
import necesse.engine.registries.ItemRegistry;
import necesse.engine.registries.PacketRegistry;
import necesse.engine.registries.WorldDataRegistry;
import waystonerework.commands.PortalModeCommand;
import waystonerework.commands.PortalPersonalCommand;
import waystonerework.commands.PortalStyleCommand;
import waystonerework.containers.NotebookContainer;
import waystonerework.containers.NotebookContainerForm;
import waystonerework.containers.PortalMenuContainer;
import waystonerework.containers.PortalMenuContainerForm;
import waystonerework.containers.ReworkedHomestoneContainer;
import waystonerework.containers.ReworkedHomestoneContainerForm;
import waystonerework.containers.WaystoneMenuContainer;
import waystonerework.containers.WaystoneMenuContainerForm;
import waystonerework.items.NotebookItem;
import waystonerework.net.PacketPortalStyle;
import waystonerework.objects.GlobalstoneObject;
import waystonerework.objects.ValheimPortalObject;
import waystonerework.world.WaystoneNetworkWorldData;

@ModEntry
public class WaystoneReworkMod {

    public static int REWORKED_HOMESTONE_CONTAINER;
    public static int WAYSTONE_MENU_CONTAINER;
    public static int PORTAL_MENU_CONTAINER;
    public static int NOTEBOOK_CONTAINER;

    // Client-side mirror of /portalstyle (synced from server via PacketPortalStyle)
    public static volatile String clientPortalStyle = WaystoneNetworkWorldData.STYLE_VALHEIM;

    public void init() {
        System.out.println("[Waystone Rework] Mod initialized for Necesse 1.4.0!");

        // Persistent WorldData for Homestone & Global Portal networks
        WorldDataRegistry.registerWorldData(WaystoneNetworkWorldData.DATA_ID, WaystoneNetworkWorldData.class);

        // Network packets
        PacketRegistry.registerPacket(PacketPortalStyle.class);

        // Objects & Items
        ValheimPortalObject.registerPortal();
        GlobalstoneObject.registerGlobalstone();
        ItemRegistry.registerItem(NotebookItem.ITEM_ID, new NotebookItem(), 10f, true);

        // Containers
        REWORKED_HOMESTONE_CONTAINER = ContainerRegistry.registerSettlementDependantLOContainer(
                (client, uniqueSeed, settlement, levelObject, content) ->
                        new ReworkedHomestoneContainerForm(client, new ReworkedHomestoneContainer(client.getClient(), uniqueSeed, settlement, levelObject, content)),
                (client, uniqueSeed, settlement, levelObject, content, serverObject) ->
                        new ReworkedHomestoneContainer(client, uniqueSeed, settlement, levelObject, content)
        );

        WAYSTONE_MENU_CONTAINER = ContainerRegistry.registerOEContainer(
                (client, uniqueSeed, oe, content) ->
                        new WaystoneMenuContainerForm(client, new WaystoneMenuContainer(client.getClient(), uniqueSeed, oe, content)),
                (client, uniqueSeed, oe, content, serverObject) ->
                        new WaystoneMenuContainer(client, uniqueSeed, oe, content)
        );

        PORTAL_MENU_CONTAINER = ContainerRegistry.registerOEContainer(
                (client, uniqueSeed, oe, content) ->
                        new PortalMenuContainerForm(client, new PortalMenuContainer(client.getClient(), uniqueSeed, oe, content)),
                (client, uniqueSeed, oe, content, serverObject) ->
                        new PortalMenuContainer(client, uniqueSeed, oe, content)
        );

        NOTEBOOK_CONTAINER = ContainerRegistry.registerContainer(
                (client, uniqueSeed, content) ->
                        new NotebookContainerForm(client, new NotebookContainer(client.getClient(), uniqueSeed, content)),
                (client, uniqueSeed, content, serverObject) ->
                        new NotebookContainer(client, uniqueSeed, content)
        );
    }

    public void initResources() {
        // Textures under resources/objects/, resources/items/ and locale/*.lang are loaded automatically
    }

    public void postInit() {
        WaystoneReworkRecipes.registerRecipes();
        CommandsManager.registerServerCommand(new PortalStyleCommand());
        CommandsManager.registerServerCommand(new PortalModeCommand());
        CommandsManager.registerServerCommand(new PortalPersonalCommand());
    }
}
