import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.WebSocket;
import java.util.concurrent.CompletionStage;

/**
 * Lightweight RFC 6455 WebSocket relay for SignGlove USB Serial Bridge.
 * Automatically retries connection if the Spring Boot server is not up yet.
 */
public class WsRelay {
    private static WebSocket connectWithRetry(HttpClient client, String url) {
        while (true) {
            try {
                WebSocket ws = client.newWebSocketBuilder()
                        .buildAsync(URI.create(url), new WebSocket.Listener() {
                            @Override
                            public CompletionStage<?> onText(WebSocket webSocket, CharSequence data, boolean last) {
                                webSocket.request(1);
                                return null;
                            }
                        }).join();
                System.out.println("[WsRelay] Connected to " + url);
                return ws;
            } catch (Exception e) {
                System.out.println("[WsRelay] Waiting for SignGlove server on " + url + " ...");
                try { Thread.sleep(2000); } catch (InterruptedException ignored) {}
            }
        }
    }

    public static void main(String[] args) throws Exception {
        String url = (args.length > 0) ? args[0] : "ws://localhost:8080/ws/sensors";
        HttpClient client = HttpClient.newHttpClient();
        WebSocket ws = connectWithRetry(client, url);

        BufferedReader reader = new BufferedReader(new InputStreamReader(System.in));
        String line;
        while ((line = reader.readLine()) != null) {
            if (!line.isBlank()) {
                try {
                    ws.sendText(line, true).join();
                } catch (Exception e) {
                    ws = connectWithRetry(client, url);
                }
            }
        }
        ws.sendClose(WebSocket.NORMAL_CLOSURE, "bye").join();
    }
}
