package com.fentknights;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.ConfigSection;

import java.awt.Color;

@ConfigGroup("fentknights")
public interface FentKnightsConfig extends Config
{
    // ========== CONNECTION SECTION ==========
    @ConfigSection(
        name = "Connection",
        description = "API connection settings",
        position = 0
    )
    String connectionSection = "connection";

    @ConfigItem(
        keyName = "apiUrl",
        name = "API URL",
        description = "The URL of the Fent Knights API server",
        section = connectionSection,
        position = 0
    )
    default String apiUrl()
    {
        return "http://fentknights.ddns.net:3001";
    }

    @ConfigItem(
        keyName = "linkCode",
        name = "Link Code",
        description = "Your 5-digit link code (get one by clicking Generate Code)",
        section = connectionSection,
        position = 1
    )
    default String linkCode()
    {
        return "";
    }

    @ConfigItem(
        keyName = "isLinked",
        name = "Account Linked",
        description = "Whether your account is linked to Discord",
        section = connectionSection,
        position = 2,
        hidden = true
    )
    default boolean isLinked()
    {
        return false;
    }

    // ========== FEATURES SECTION ==========
    @ConfigSection(
        name = "Features",
        description = "Plugin feature toggles",
        position = 1
    )
    String featuresSection = "features";

    @ConfigItem(
        keyName = "sendLevelUps",
        name = "Send Level Ups",
        description = "Automatically send level up notifications to Discord",
        section = featuresSection,
        position = 0
    )
    default boolean sendLevelUps()
    {
        return true;
    }

    @ConfigItem(
        keyName = "sendDrops",
        name = "Send Rare Drops",
        description = "Automatically send valuable drop notifications to Discord",
        section = featuresSection,
        position = 1
    )
    default boolean sendDrops()
    {
        return true;
    }

    @ConfigItem(
        keyName = "dropValueThreshold",
        name = "Drop Value Threshold",
        description = "Minimum GP value for a drop to be reported",
        section = featuresSection,
        position = 2
    )
    default int dropValueThreshold()
    {
        return 100000; // 100k default
    }

    @ConfigItem(
        keyName = "showClanmates",
        name = "Highlight Clanmates",
        description = "Show a special indicator for Fent Knights clanmates",
        section = featuresSection,
        position = 3
    )
    default boolean showClanmates()
    {
        return true;
    }

    // ========== DISPLAY SECTION ==========
    @ConfigSection(
        name = "Display",
        description = "Visual settings",
        position = 2
    )
    String displaySection = "display";

    @ConfigItem(
        keyName = "clanmateColor",
        name = "Clanmate Color",
        description = "Color to highlight clanmates with",
        section = displaySection,
        position = 0
    )
    default Color clanmateColor()
    {
        return new Color(0, 255, 128); // Fent Knights green
    }

    @ConfigItem(
        keyName = "showOverlay",
        name = "Show Status Overlay",
        description = "Show connection status overlay",
        section = displaySection,
        position = 1
    )
    default boolean showOverlay()
    {
        return true;
    }

    @ConfigItem(
        keyName = "showOnlineClanmates",
        name = "Show Online Clanmates",
        description = "Show list of online clanmates in overlay",
        section = displaySection,
        position = 2
    )
    default boolean showOnlineClanmates()
    {
        return true;
    }
}
