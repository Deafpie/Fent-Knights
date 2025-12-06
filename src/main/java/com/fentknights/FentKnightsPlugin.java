package com.fentknights;

import com.google.inject.Provides;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.*;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.events.*;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.ui.overlay.OverlayManager;

import javax.inject.Inject;
import java.util.*;
import java.util.concurrent.*;

@Slf4j
@PluginDescriptor(
    name = "Fent Knights",
    description = "Connect with your Fent Knights clanmates! Track stats, share achievements, and see who's online.",
    tags = {"clan", "fent", "knights", "discord", "social"}
)
public class FentKnightsPlugin extends Plugin
{
    @Inject
    private Client client;

    @Inject
    private ClientThread clientThread;

    @Inject
    private FentKnightsConfig config;

    @Inject
    private OverlayManager overlayManager;

    @Inject
    private ConfigManager configManager;

    @Inject
    private FentKnightsOverlay overlay;

    @Inject
    private FentKnightsApiClient apiClient;

    @Getter
    private boolean connected = false;

    @Getter
    private String linkCode = null;

    @Getter
    private List<OnlineClanmate> onlineClanmates = new ArrayList<>();

    // Track previous skill levels for level-up detection
    private final Map<Skill, Integer> previousLevels = new EnumMap<>(Skill.class);
    
    // Scheduled executor for heartbeats
    private ScheduledExecutorService heartbeatExecutor;

    // Set of known clanmate usernames (lowercase)
    @Getter
    private final Set<String> clanmateNames = ConcurrentHashMap.newKeySet();

    @Override
    protected void startUp() throws Exception
    {
        log.info("Fent Knights plugin starting up!");
        
        overlayManager.add(overlay);
        
        // Start heartbeat scheduler
        heartbeatExecutor = Executors.newSingleThreadScheduledExecutor();
        heartbeatExecutor.scheduleAtFixedRate(this::sendHeartbeat, 10, 30, TimeUnit.SECONDS);
        
        // Fetch online clanmates periodically
        heartbeatExecutor.scheduleAtFixedRate(this::fetchOnlineClanmates, 5, 60, TimeUnit.SECONDS);
        
        // Check if already linked
        if (config.isLinked())
        {
            connected = true;
            log.info("Account is already linked!");
        }
    }

    @Override
    protected void shutDown() throws Exception
    {
        log.info("Fent Knights plugin shutting down!");
        
        overlayManager.remove(overlay);
        
        // Send offline notification
        if (connected)
        {
            apiClient.sendOffline();
        }
        
        // Shutdown executor
        if (heartbeatExecutor != null)
        {
            heartbeatExecutor.shutdown();
        }
        
        previousLevels.clear();
        onlineClanmates.clear();
        clanmateNames.clear();
    }

    @Provides
    FentKnightsConfig provideConfig(ConfigManager configManager)
    {
        return configManager.getConfig(FentKnightsConfig.class);
    }

    @Subscribe
    public void onGameStateChanged(GameStateChanged event)
    {
        if (event.getGameState() == GameState.LOGGED_IN)
        {
            // Initialize previous levels when logging in
            clientThread.invokeLater(() -> {
                for (Skill skill : Skill.values())
                {
                    if (skill != Skill.OVERALL)
                    {
                        previousLevels.put(skill, client.getRealSkillLevel(skill));
                    }
                }
            });
            
            // Send login heartbeat
            sendHeartbeat();
        }
        else if (event.getGameState() == GameState.LOGIN_SCREEN)
        {
            // Clear levels when logging out
            previousLevels.clear();
        }
    }

    @Subscribe
    public void onStatChanged(StatChanged event)
    {
        if (!config.sendLevelUps() || !connected)
        {
            return;
        }

        Skill skill = event.getSkill();
        int currentLevel = event.getLevel();
        Integer previousLevel = previousLevels.get(skill);

        if (previousLevel != null && currentLevel > previousLevel)
        {
            // Level up detected!
            log.info("Level up detected: {} {} -> {}", skill.getName(), previousLevel, currentLevel);
            
            // Calculate total level
            int totalLevel = 0;
            for (Skill s : Skill.values())
            {
                if (s != Skill.OVERALL)
                {
                    totalLevel += client.getRealSkillLevel(s);
                }
            }

            apiClient.sendLevelUp(skill.getName(), currentLevel, totalLevel);
        }

        // Update tracked level
        previousLevels.put(skill, currentLevel);
    }

    @Subscribe
    public void onChatMessage(ChatMessage event)
    {
        if (event.getType() != ChatMessageType.GAMEMESSAGE)
        {
            return;
        }

        String message = event.getMessage();
        
        // Detect valuable drops (Collection log format)
        if (message.contains("Valuable drop:") && config.sendDrops())
        {
            // Parse the drop message
            // Format: "Valuable drop: [item] ([price] coins)"
            parseAndSendDrop(message);
        }
    }

    @Subscribe
    public void onConfigChanged(ConfigChanged event)
    {
        if (!event.getGroup().equals("fentknights"))
        {
            return;
        }

        // Handle config changes
        if (event.getKey().equals("apiUrl"))
        {
            log.info("API URL changed to: {}", config.apiUrl());
        }
    }

    /**
     * Generate a new link code for this account
     */
    public void generateLinkCode()
    {
        if (client.getGameState() != GameState.LOGGED_IN)
        {
            log.warn("Must be logged in to generate link code");
            return;
        }

        String username = client.getLocalPlayer().getName();
        long accountHash = client.getAccountHash();

        apiClient.generateLinkCode(username, accountHash, (code) -> {
            this.linkCode = code;
            log.info("Generated link code: {}", code);
        });
    }

    /**
     * Send heartbeat to server
     */
    private void sendHeartbeat()
    {
        if (client.getGameState() != GameState.LOGGED_IN)
        {
            return;
        }

        try
        {
            Player localPlayer = client.getLocalPlayer();
            if (localPlayer == null)
            {
                return;
            }

            String username = localPlayer.getName();
            int world = client.getWorld();
            WorldPoint location = localPlayer.getWorldLocation();
            
            // Build stats map
            Map<String, Integer> stats = new HashMap<>();
            for (Skill skill : Skill.values())
            {
                if (skill != Skill.OVERALL)
                {
                    stats.put(skill.getName().toLowerCase(), client.getRealSkillLevel(skill));
                }
            }

            apiClient.sendHeartbeat(username, world, location, stats);
        }
        catch (Exception e)
        {
            log.error("Error sending heartbeat", e);
        }
    }

    /**
     * Fetch online clanmates from API
     */
    private void fetchOnlineClanmates()
    {
        apiClient.getOnlineClanmates((clanmates) -> {
            this.onlineClanmates = clanmates;
            
            // Update clanmate names set for highlighting
            clanmateNames.clear();
            for (OnlineClanmate cm : clanmates)
            {
                clanmateNames.add(cm.getUsername().toLowerCase());
            }
        });
    }

    /**
     * Parse a valuable drop message and send to API
     */
    private void parseAndSendDrop(String message)
    {
        try
        {
            // Remove color tags
            message = message.replaceAll("<[^>]+>", "");
            
            // Parse format: "Valuable drop: Item Name (123,456 coins)"
            int startIdx = message.indexOf("Valuable drop:") + 14;
            int endIdx = message.lastIndexOf("(");
            
            if (endIdx > startIdx)
            {
                String itemName = message.substring(startIdx, endIdx).trim();
                
                // Parse value
                int valueStart = message.lastIndexOf("(") + 1;
                int valueEnd = message.lastIndexOf(" coins");
                
                if (valueEnd > valueStart)
                {
                    String valueStr = message.substring(valueStart, valueEnd).replace(",", "");
                    int value = Integer.parseInt(valueStr);
                    
                    if (value >= config.dropValueThreshold())
                    {
                        log.info("Valuable drop: {} worth {} gp", itemName, value);
                        apiClient.sendDrop(itemName, value);
                    }
                }
            }
        }
        catch (Exception e)
        {
            log.error("Error parsing drop message: {}", message, e);
        }
    }

    /**
     * Check if a player is a known clanmate
     */
    public boolean isClanmate(String username)
    {
        return clanmateNames.contains(username.toLowerCase());
    }

    /**
     * Simple data class for online clanmates
     */
    @Getter
    public static class OnlineClanmate
    {
        private final String username;
        private final int world;
        private final String location;

        public OnlineClanmate(String username, int world, String location)
        {
            this.username = username;
            this.world = world;
            this.location = location;
        }
    }
}
