package waystonerework.commands;

import necesse.engine.commands.CmdParameter;
import necesse.engine.commands.CommandLog;
import necesse.engine.commands.ModularChatCommand;
import necesse.engine.commands.PermissionLevel;
import necesse.engine.commands.parameterHandlers.PresetStringParameterHandler;
import necesse.engine.localization.message.LocalMessage;
import necesse.engine.network.client.Client;
import necesse.engine.network.packet.PacketChatMessage;
import necesse.engine.network.server.Server;
import necesse.engine.network.server.ServerClient;
import waystonerework.net.PacketPortalStyle;
import waystonerework.world.WaystoneNetworkWorldData;

/**
 * Admin command: /portalstyle <valheim|necesse>
 * Chooses which global portal style is active for crafting without breaking existing portals.
 */
public class PortalStyleCommand extends ModularChatCommand {

    public PortalStyleCommand() {
        super(
                "portalstyle",
                "Sets the active global portal style (valheim or necesse)",
                PermissionLevel.ADMIN,
                false,
                new CmdParameter("style", new PresetStringParameterHandler("valheim", "necesse"), true)
        );
    }

    @Override
    public void runModular(Client client, Server server, ServerClient serverClient, Object[] args, String[] errors, CommandLog logs) {
        if (server == null || server.world == null || server.world.worldEntity == null) {
            return;
        }
        WaystoneNetworkWorldData data = WaystoneNetworkWorldData.getData(server.world.worldEntity);
        if (data == null) {
            return;
        }
        String arg = (args != null && args.length > 0 && args[0] instanceof String) ? (String) args[0] : null;
        if (arg == null || arg.isEmpty()) {
            logs.add(new LocalMessage("ui", "cmdportalstylecurrent", "style", data.getPortalStyle()));
            return;
        }
        data.setPortalStyle(arg);
        server.network.sendToAllClients(new PacketPortalStyle(data.getPortalStyle()));
        server.network.sendToAllClients(new PacketChatMessage(
                new LocalMessage("ui", "cmdportalstyleset", "style", data.getPortalStyle())
        ));
    }
}
