package de.streamstudio;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.WebSocket;
import java.util.concurrent.CompletionStage;

/** Verbindung zur Stream-Studio-App auf dem PC (WebSocket auf localhost). */
final class StreamClient {
    static volatile boolean connected, live, recording;
    static volatile String message = "";

    private static volatile WebSocket socket;
    private static volatile boolean connecting;
    private static final StringBuilder buffer = new StringBuilder();

    private StreamClient() {}

    static synchronized void connect() {
        if (socket != null || connecting) return;
        connecting = true;
        HttpClient.newHttpClient().newWebSocketBuilder()
            .buildAsync(URI.create("ws://127.0.0.1:8765"), new WebSocket.Listener() {
                @Override
                public void onOpen(WebSocket ws) {
                    socket = ws;
                    connected = true;
                    connecting = false;
                    message = "";
                    ws.request(1);
                    send("status");
                }

                @Override
                public CompletionStage<?> onText(WebSocket ws, CharSequence data, boolean last) {
                    buffer.append(data);
                    if (last) {
                        handle(buffer.toString());
                        buffer.setLength(0);
                    }
                    ws.request(1);
                    return null;
                }

                @Override
                public CompletionStage<?> onClose(WebSocket ws, int code, String reason) {
                    reset("Connection closed");
                    return null;
                }

                @Override
                public void onError(WebSocket ws, Throwable t) {
                    reset("Connection error");
                }
            })
            .exceptionally(t -> {
                reset("Stream Studio app not found");
                return null;
            });
    }

    static void send(String cmd) {
        WebSocket ws = socket;
        if (ws != null) ws.sendText("{\"cmd\":\"" + cmd + "\"}", true);
    }

    private static void handle(String json) {
        try {
            JsonObject o = JsonParser.parseString(json).getAsJsonObject();
            live = o.get("live").getAsBoolean();
            recording = o.get("recording").getAsBoolean();
            message = o.has("message") ? o.get("message").getAsString() : "";
        } catch (Exception ignored) {
        }
    }

    private static synchronized void reset(String msg) {
        socket = null;
        connecting = false;
        connected = false;
        live = false;
        recording = false;
        message = msg;
    }
}
