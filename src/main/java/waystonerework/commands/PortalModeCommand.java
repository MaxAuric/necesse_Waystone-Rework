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
import waystonerework.world.WaystoneNetworkWorldData;

/**
 * Admin command: /portalmode <global|team|personal>
 * Sets server-wide global portal access policy and refreshes all loaded portals immediately.
 */
public class PortalModeCommand extends ModularChatCommand {

    public PortalModeCommand() {
        super(
                "portalmode",
                "Sets server global portal access mode (global, team, or personal)",
                PermissionLevel.ADMIN,
                false,
                new CmdParameter("mode", new PresetStringParameterHandler("global", "team", "personal"), true)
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
            logs.add(new LocalMessage("ui", "cmdportalmodecurrent", "mode", data.getPortalMode()));
            return;
        }
        data.setPortalMode(arg, server);
        server.network.sendToAllClients(new PacketChatMessage(
                new LocalMessage("ui", "cmdportalmodeset", "mode", data.getPortalMode())
        ));
    }
}
