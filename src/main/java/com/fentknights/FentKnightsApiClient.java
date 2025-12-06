package com.fentknights;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.coords.WorldPoint;
import okhttp3.*;

import javax.inject.Inject;
import javax.inject.Singleton;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

@Slf4j
@Singleton
public class FentKnightsApiClient
{
    private static final MediaType JSON = MediaType.parse("application/json; charset=utf-8");
    
    private final OkHttpClient httpClient;
    private final Gson gson;
    private final FentKnightsConfig config;
    
    private String accountHash;

    @Inject
    public FentKnightsApiClient(FentKnightsConfig config)
    {
        this.config = config;
        this.httpClient = new OkHttpClient.Builder()
            .connectTimeout(10, java.util.concurrent.TimeUnit.SECONDS)
            .readTimeout(10, java.util.concurrent.TimeUnit.SECONDS)
            .build();
        this.gson = new Gson();
    }

    /**
     * Set the account hash for API calls
     */
    public void setAccountHash(long hash)
    {
        this.accountHash = String.valueOf(hash);
    }

    /**
     * Generate a link code for the player
     */
    public void generateLinkCode(String username, long accountHash, Consumer<String> callback)
    {
        setAccountHash(accountHash);
        
        JsonObject body = new JsonObject();
        body.addProperty("osrsUsername", username);
        body.addProperty("accountHash", String.valueOf(accountHash));

        post("/api/link/generate", body, response -> {
            try
            {
                if (response.isSuccessful() && response.body() != null)
                {
                    JsonObject json = gson.fromJson(response.body().string(), JsonObject.class);
                    String code = json.get("code").getAsString();
                    callback.accept(code);
                }
                else
                {
                    log.error("Failed to generate link code: {}", response.code());
                    callback.accept(null);
                }
            }
            catch (Exception e)
            {
                log.error("Error parsing link code response", e);
                callback.accept(null);
            }
        });
    }

    /**
     * Send heartbeat to server
     */
    public void sendHeartbeat(String username, int world, WorldPoint location, Map<String, Integer> stats)
    {
        if (accountHash == null)
        {
            return;
        }

        JsonObject body = new JsonObject();
        body.addProperty("accountHash", accountHash);
        body.addProperty("osrsUsername", username);
        body.addProperty("world", world);
        
        if (location != null)
        {
            JsonObject loc = new JsonObject();
            loc.addProperty("x", location.getX());
            loc.addProperty("y", location.getY());
            loc.addProperty("plane", location.getPlane());
            body.add("location", loc);
        }

        if (stats != null)
        {
            JsonObject statsJson = new JsonObject();
            for (Map.Entry<String, Integer> entry : stats.entrySet())
            {
                statsJson.addProperty(entry.getKey(), entry.getValue());
            }
            body.add("stats", statsJson);
        }

        post("/api/heartbeat", body, response -> {
            if (!response.isSuccessful())
            {
                log.warn("Heartbeat failed: {}", response.code());
            }
        });
    }

    /**
     * Send offline notification
     */
    public void sendOffline()
    {
        if (accountHash == null)
        {
            return;
        }

        JsonObject body = new JsonObject();
        body.addProperty("accountHash", accountHash);

        post("/api/offline", body, response -> {
            log.debug("Offline notification sent");
        });
    }

    /**
     * Send level up notification
     */
    public void sendLevelUp(String skill, int level, int totalLevel)
    {
        if (accountHash == null)
        {
            return;
        }

        JsonObject body = new JsonObject();
        body.addProperty("accountHash", accountHash);
        body.addProperty("skill", skill);
        body.addProperty("level", level);
        body.addProperty("totalLevel", totalLevel);

        post("/api/event/levelup", body, response -> {
            if (response.isSuccessful())
            {
                log.info("Level up sent to Discord: {} {}", skill, level);
            }
            else
            {
                log.warn("Failed to send level up: {}", response.code());
            }
        });
    }

    /**
     * Send drop notification
     */
    public void sendDrop(String itemName, int value)
    {
        if (accountHash == null)
        {
            return;
        }

        JsonObject body = new JsonObject();
        body.addProperty("accountHash", accountHash);
        body.addProperty("type", "drop");
        
        JsonObject data = new JsonObject();
        data.addProperty("item", itemName);
        data.addProperty("value", value);
        body.add("data", data);

        post("/api/event/achievement", body, response -> {
            if (response.isSuccessful())
            {
                log.info("Drop sent to Discord: {} ({} gp)", itemName, value);
            }
        });
    }

    /**
     * Get online clanmates
     */
    public void getOnlineClanmates(Consumer<List<FentKnightsPlugin.OnlineClanmate>> callback)
    {
        get("/api/clan/online", response -> {
            try
            {
                if (response.isSuccessful() && response.body() != null)
                {
                    JsonObject json = gson.fromJson(response.body().string(), JsonObject.class);
                    JsonArray members = json.getAsJsonArray("members");
                    
                    List<FentKnightsPlugin.OnlineClanmate> clanmates = new ArrayList<>();
                    for (int i = 0; i < members.size(); i++)
                    {
                        JsonObject member = members.get(i).getAsJsonObject();
                        String username = member.get("osrsUsername").getAsString();
                        int world = member.has("world") ? member.get("world").getAsInt() : 0;
                        String location = member.has("location") ? member.get("location").toString() : "";
                        
                        clanmates.add(new FentKnightsPlugin.OnlineClanmate(username, world, location));
                    }
                    
                    callback.accept(clanmates);
                }
                else
                {
                    callback.accept(new ArrayList<>());
                }
            }
            catch (Exception e)
            {
                log.error("Error fetching online clanmates", e);
                callback.accept(new ArrayList<>());
            }
        });
    }

    /**
     * HTTP POST helper
     */
    private void post(String endpoint, JsonObject body, Consumer<Response> callback)
    {
        String url = config.apiUrl() + endpoint;
        RequestBody requestBody = RequestBody.create(gson.toJson(body), JSON);
        
        Request request = new Request.Builder()
            .url(url)
            .post(requestBody)
            .build();

        httpClient.newCall(request).enqueue(new Callback()
        {
            @Override
            public void onFailure(Call call, IOException e)
            {
                log.debug("API call failed: {} - {}", endpoint, e.getMessage());
            }

            @Override
            public void onResponse(Call call, Response response)
            {
                try
                {
                    callback.accept(response);
                }
                finally
                {
                    response.close();
                }
            }
        });
    }

    /**
     * HTTP GET helper
     */
    private void get(String endpoint, Consumer<Response> callback)
    {
        String url = config.apiUrl() + endpoint;
        
        Request request = new Request.Builder()
            .url(url)
            .get()
            .build();

        httpClient.newCall(request).enqueue(new Callback()
        {
            @Override
            public void onFailure(Call call, IOException e)
            {
                log.debug("API call failed: {} - {}", endpoint, e.getMessage());
            }

            @Override
            public void onResponse(Call call, Response response)
            {
                try
                {
                    callback.accept(response);
                }
                finally
                {
                    response.close();
                }
            }
        });
    }
}
