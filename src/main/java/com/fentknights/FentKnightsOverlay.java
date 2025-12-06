package com.fentknights;

import net.runelite.api.Client;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;
import net.runelite.client.ui.overlay.OverlayPriority;
import net.runelite.client.ui.overlay.components.LineComponent;
import net.runelite.client.ui.overlay.components.PanelComponent;
import net.runelite.client.ui.overlay.components.TitleComponent;

import javax.inject.Inject;
import java.awt.*;

public class FentKnightsOverlay extends Overlay
{
    private final Client client;
    private final FentKnightsPlugin plugin;
    private final FentKnightsConfig config;
    private final PanelComponent panelComponent = new PanelComponent();

    @Inject
    public FentKnightsOverlay(Client client, FentKnightsPlugin plugin, FentKnightsConfig config)
    {
        this.client = client;
        this.plugin = plugin;
        this.config = config;
        
        setPosition(OverlayPosition.TOP_LEFT);
        setLayer(OverlayLayer.ABOVE_SCENE);
        setPriority(OverlayPriority.LOW);
    }

    @Override
    public Dimension render(Graphics2D graphics)
    {
        if (!config.showOverlay())
        {
            return null;
        }

        panelComponent.getChildren().clear();

        // Title
        panelComponent.getChildren().add(TitleComponent.builder()
            .text("Fent Knights")
            .color(config.clanmateColor())
            .build());

        // Connection status
        String status = plugin.isConnected() ? "Connected" : "Not Linked";
        Color statusColor = plugin.isConnected() ? Color.GREEN : Color.YELLOW;
        
        panelComponent.getChildren().add(LineComponent.builder()
            .left("Status:")
            .right(status)
            .rightColor(statusColor)
            .build());

        // Show link code if generated
        if (plugin.getLinkCode() != null)
        {
            panelComponent.getChildren().add(LineComponent.builder()
                .left("Link Code:")
                .right(plugin.getLinkCode())
                .rightColor(Color.CYAN)
                .build());
        }

        // Show online clanmates count
        if (config.showOnlineClanmates() && plugin.isConnected())
        {
            int onlineCount = plugin.getOnlineClanmates().size();
            panelComponent.getChildren().add(LineComponent.builder()
                .left("Online:")
                .right(String.valueOf(onlineCount))
                .rightColor(onlineCount > 0 ? Color.GREEN : Color.GRAY)
                .build());

            // List clanmates (max 5)
            int shown = 0;
            for (FentKnightsPlugin.OnlineClanmate clanmate : plugin.getOnlineClanmates())
            {
                if (shown >= 5) break;
                
                String worldText = clanmate.getWorld() > 0 ? " (W" + clanmate.getWorld() + ")" : "";
                panelComponent.getChildren().add(LineComponent.builder()
                    .left("  " + clanmate.getUsername())
                    .right(worldText)
                    .leftColor(config.clanmateColor())
                    .build());
                shown++;
            }
            
            if (plugin.getOnlineClanmates().size() > 5)
            {
                panelComponent.getChildren().add(LineComponent.builder()
                    .left("  +" + (plugin.getOnlineClanmates().size() - 5) + " more")
                    .leftColor(Color.GRAY)
                    .build());
            }
        }

        panelComponent.setPreferredSize(new Dimension(150, 0));
        
        return panelComponent.render(graphics);
    }
}
