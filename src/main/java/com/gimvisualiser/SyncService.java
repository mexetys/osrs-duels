package com.gimvisualiser;

import com.gimvisualiser.models.SyncPayload;
import com.google.gson.Gson;
import okhttp3.Call;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import okhttp3.Callback;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

import javax.inject.Inject;
import javax.inject.Singleton;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.zip.GZIPOutputStream;

@Singleton
public class SyncService
{
    private static final Logger log = LoggerFactory.getLogger(SyncService.class);

    private static final MediaType JSON = MediaType.get("application/json; charset=utf-8");
    private static final MediaType GZIP_JSON = MediaType.get("application/json");
    private static final int GZIP_THRESHOLD = 5 * 1024; // 5KB
    private static final long DEBOUNCE_MS = 500;
    private static final int MAX_RETRY_QUEUE_SIZE = 10;
    private static final long RETRY_INTERVAL_MS = 30000; // 30 seconds

    private final OkHttpClient httpClient;
    private final Gson gson;
    private final GimVisualiserConfig config;
    private final ScheduledExecutorService scheduler;
    private final Queue<SyncPayload> retryQueue;

    private ScheduledFuture<?> pendingSync;
    private SyncPayload pendingPayload;
    private volatile SyncStatus status = SyncStatus.DISCONNECTED;
    private volatile long lastSyncTime = 0;
    private volatile String lastError = null;

    private SyncStatusListener statusListener;

    public enum SyncStatus
    {
        CONNECTED,
        SYNCING,
        DISCONNECTED,
        ERROR
    }

    public interface SyncStatusListener
    {
        void onStatusChange(SyncStatus status, long lastSyncTime, String error);
    }

    @Inject
    public SyncService(GimVisualiserConfig config, Gson gson, OkHttpClient httpClient)
    {
        this.config = config;
        this.gson = gson;
        this.httpClient = httpClient;
        this.scheduler = Executors.newSingleThreadScheduledExecutor();
        this.retryQueue = new ConcurrentLinkedQueue<>();

        // Start retry processor
        scheduler.scheduleAtFixedRate(this::processRetryQueue, RETRY_INTERVAL_MS, RETRY_INTERVAL_MS, TimeUnit.MILLISECONDS);
    }

    public void setStatusListener(SyncStatusListener listener)
    {
        this.statusListener = listener;
    }

    public void scheduleSync(SyncPayload payload)
    {
        if (!config.syncEnabled() || config.apiSyncKey().isEmpty())
        {
            log.debug("Sync disabled or no API key configured");
            return;
        }

        synchronized (this)
        {
            pendingPayload = payload;

            if (pendingSync != null && !pendingSync.isDone())
            {
                pendingSync.cancel(false);
            }

            pendingSync = scheduler.schedule(this::executeSync, DEBOUNCE_MS, TimeUnit.MILLISECONDS);
        }
    }

    private void executeSync()
    {
        SyncPayload payload;
        synchronized (this)
        {
            payload = pendingPayload;
            pendingPayload = null;
        }

        if (payload == null)
        {
            return;
        }

        sendSync(payload, false);
    }

    private void sendSync(SyncPayload payload, boolean isRetry)
    {
        updateStatus(SyncStatus.SYNCING, null);

        String json = gson.toJson(payload);
        byte[] body = json.getBytes(StandardCharsets.UTF_8);
        boolean useGzip = body.length > GZIP_THRESHOLD;

        RequestBody requestBody;
        Request.Builder requestBuilder = new Request.Builder()
            .url(config.apiBaseUrl() + "/api/sync")
            .addHeader("Authorization", "Bearer " + config.apiSyncKey());

        if (useGzip)
        {
            try
            {
                byte[] gzipped = gzip(body);
                requestBody = RequestBody.create(GZIP_JSON, gzipped);
                requestBuilder.addHeader("Content-Encoding", "gzip");
                log.debug("Using GZIP compression: {} -> {} bytes", body.length, gzipped.length);
            }
            catch (IOException e)
            {
                log.error("Failed to GZIP payload", e);
                requestBody = RequestBody.create(JSON, body);
            }
        }
        else
        {
            requestBody = RequestBody.create(JSON, body);
        }

        Request request = requestBuilder.post(requestBody).build();

        httpClient.newCall(request).enqueue(new Callback()
        {
            @Override
            public void onFailure(Call call, IOException e)
            {
                log.error("Sync failed", e);
                handleSyncFailure(payload, isRetry, e.getMessage());
            }

            @Override
            public void onResponse(Call call, Response response)
            {
                try
                {
                    if (response.isSuccessful())
                    {
                        lastSyncTime = System.currentTimeMillis();
                        updateStatus(SyncStatus.CONNECTED, null);
                        log.info("Sync successful for {}", payload.getRsn());
                    }
                    else
                    {
                        String errorBody = response.body() != null ? response.body().string() : "Unknown error";
                        log.error("Sync failed with status {}: {}", response.code(), errorBody);
                        handleSyncFailure(payload, isRetry, "HTTP " + response.code() + ": " + errorBody);
                    }
                }
                catch (IOException e)
                {
                    log.error("Error reading response", e);
                    handleSyncFailure(payload, isRetry, e.getMessage());
                }
                finally
                {
                    response.close();
                }
            }
        });
    }

    private void handleSyncFailure(SyncPayload payload, boolean isRetry, String error)
    {
        updateStatus(SyncStatus.ERROR, error);

        if (!isRetry && retryQueue.size() < MAX_RETRY_QUEUE_SIZE)
        {
            retryQueue.offer(payload);
            log.debug("Added payload to retry queue. Queue size: {}", retryQueue.size());
        }
    }

    private void processRetryQueue()
    {
        SyncPayload payload = retryQueue.poll();
        if (payload != null)
        {
            log.debug("Retrying sync from queue. Remaining: {}", retryQueue.size());
            // Update timestamp for retry
            payload = SyncPayload.builder()
                .rsn(payload.getRsn())
                .timestamp(System.currentTimeMillis())
                .combatLevel(payload.getCombatLevel())
                .bank(payload.getBank())
                .inventory(payload.getInventory())
                .equipment(payload.getEquipment())
                .skills(payload.getSkills())
                .collectionLog(payload.getCollectionLog())
                .lootingBag(payload.getLootingBag())
                .build();
            sendSync(payload, true);
        }
    }

    private void updateStatus(SyncStatus newStatus, String error)
    {
        this.status = newStatus;
        this.lastError = error;

        if (statusListener != null)
        {
            statusListener.onStatusChange(status, lastSyncTime, lastError);
        }
    }

    private byte[] gzip(byte[] data) throws IOException
    {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try (GZIPOutputStream gzos = new GZIPOutputStream(baos))
        {
            gzos.write(data);
        }
        return baos.toByteArray();
    }

    public SyncStatus getStatus()
    {
        return status;
    }

    public long getLastSyncTime()
    {
        return lastSyncTime;
    }

    public String getLastError()
    {
        return lastError;
    }

    public void forceSync(SyncPayload payload)
    {
        sendSync(payload, false);
    }

    public void shutdown()
    {
        scheduler.shutdown();
        try
        {
            if (!scheduler.awaitTermination(5, TimeUnit.SECONDS))
            {
                scheduler.shutdownNow();
            }
        }
        catch (InterruptedException e)
        {
            log.debug("Shutdown interrupted, forcing shutdown");
            scheduler.shutdownNow();
        }
    }
}
