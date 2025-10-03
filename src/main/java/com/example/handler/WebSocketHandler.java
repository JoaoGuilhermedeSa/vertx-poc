package com.example.handler;

import io.vertx.core.http.ServerWebSocket;
import io.vertx.core.json.JsonObject;
import io.vertx.ext.web.RoutingContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashSet;
import java.util.Set;

public class WebSocketHandler {

    private static final Logger logger = LoggerFactory.getLogger(WebSocketHandler.class);
    private final Set<ServerWebSocket> wsConnections = new HashSet<>();

    public void handleWebSocket(ServerWebSocket ws) {
        if (!"/ws".equals(ws.path())) {
            ws.reject();
            return;
        }

        logger.info("WebSocket connection established: {}", ws.textHandlerID());
        wsConnections.add(ws);

        // Send welcome message
        ws.writeTextMessage(new JsonObject()
            .put("type", "system")
            .put("message", "Connected to WebSocket server")
            .put("connections", wsConnections.size())
            .encode());

        // Broadcast to all connections
        broadcastMessage(new JsonObject()
            .put("type", "system")
            .put("message", "New user joined")
            .put("connections", wsConnections.size()), ws);

        // Handle incoming messages
        ws.textMessageHandler(message -> {
            logger.info("Received WebSocket message: {}", message);

            try {
                JsonObject json = new JsonObject(message);
                json.put("timestamp", System.currentTimeMillis());

                // Broadcast to all clients
                broadcastMessage(json, null);
            } catch (Exception e) {
                ws.writeTextMessage(new JsonObject()
                    .put("type", "error")
                    .put("message", "Invalid JSON format")
                    .encode());
            }
        });

        // Handle close
        ws.closeHandler(v -> {
            logger.info("WebSocket connection closed: {}", ws.textHandlerID());
            wsConnections.remove(ws);

            broadcastMessage(new JsonObject()
                .put("type", "system")
                .put("message", "User left")
                .put("connections", wsConnections.size()), null);
        });

        // Handle exceptions
        ws.exceptionHandler(err -> {
            logger.error("WebSocket error", err);
            wsConnections.remove(ws);
        });
    }

    private void broadcastMessage(JsonObject message, ServerWebSocket exclude) {
        String messageStr = message.encode();
        wsConnections.forEach(ws -> {
            if (ws != exclude && !ws.isClosed()) {
                ws.writeTextMessage(messageStr);
            }
        });
    }

    public void websocketPage(RoutingContext ctx) {
        ctx.response()
            .putHeader("content-type", "text/html; charset=utf-8")
            .end("""
                <!DOCTYPE html>
                <html>
                <head>
                    <title>WebSocket Chat Demo</title>
                    <style>
                        body { font-family: Arial, sans-serif; max-width: 800px; margin: 50px auto; padding: 20px; }
                        #messages { border: 1px solid #ccc; height: 400px; overflow-y: scroll; padding: 10px; margin-bottom: 10px; background: #f9f9f9; }
                        .message { margin: 5px 0; padding: 5px; border-radius: 3px; }
                        .system { background: #e3f2fd; color: #1976d2; }
                        .user { background: #fff; }
                        .error { background: #ffebee; color: #c62828; }
                        input[type="text"] { width: 70%; padding: 10px; font-size: 14px; }
                        button { padding: 10px 20px; font-size: 14px; cursor: pointer; }
                        .status { padding: 10px; margin-bottom: 10px; border-radius: 3px; }
                        .connected { background: #c8e6c9; color: #2e7d32; }
                        .disconnected { background: #ffcdd2; color: #c62828; }
                    </style>
                </head>
                <body>
                    <h1>WebSocket Chat Demo</h1>
                    <div id="status" class="status disconnected">Disconnected</div>
                    <div id="messages"></div>
                    <div>
                        <input type="text" id="messageInput" placeholder="Type your message..." />
                        <button onclick="sendMessage()">Send</button>
                        <button onclick="connect()">Connect</button>
                        <button onclick="disconnect()">Disconnect</button>
                    </div>
                    
                    <script>
                        let ws = null;
                        const messagesDiv = document.getElementById('messages');
                        const statusDiv = document.getElementById('status');
                        const messageInput = document.getElementById('messageInput');
                        
                        function connect() {
                            if (ws && ws.readyState === WebSocket.OPEN) {
                                addMessage('Already connected', 'system');
                                return;
                            }
                            
                            ws = new WebSocket('ws://' + window.location.host + '/ws');
                            
                            ws.onopen = function() {
                                updateStatus('Connected', true);
                                addMessage('Connected to server', 'system');
                            };
                            
                            ws.onmessage = function(event) {
                                try {
                                    const data = JSON.parse(event.data);
                                    addMessage(data.message || JSON.stringify(data), data.type || 'user');
                                } catch (e) {
                                    addMessage(event.data, 'user');
                                }
                            };
                            
                            ws.onclose = function() {
                                updateStatus('Disconnected', false);
                                addMessage('Disconnected from server', 'system');
                            };
                            
                            ws.onerror = function(error) {
                                addMessage('WebSocket error occurred', 'error');
                                console.error('WebSocket error:', error);
                            };
                        }
                        
                        function disconnect() {
                            if (ws) {
                                ws.close();
                                ws = null;
                            }
                        }
                        
                        function sendMessage() {
                            if (!ws || ws.readyState !== WebSocket.OPEN) {
                                addMessage('Not connected to server', 'error');
                                return;
                            }
                            
                            const message = messageInput.value.trim();
                            if (message) {
                                const data = {
                                    type: 'message',
                                    message: message,
                                    sender: 'User-' + Math.floor(Math.random() * 1000)
                                };
                                ws.send(JSON.stringify(data));
                                messageInput.value = '';
                            }
                        }
                        
                        function addMessage(text, type) {
                            const div = document.createElement('div');
                            div.className = 'message ' + type;
                            div.textContent = new Date().toLocaleTimeString() + ' - ' + text;
                            messagesDiv.appendChild(div);
                            messagesDiv.scrollTop = messagesDiv.scrollHeight;
                        }
                        
                        function updateStatus(text, connected) {
                            statusDiv.textContent = text;
                            statusDiv.className = 'status ' + (connected ? 'connected' : 'disconnected');
                        }
                        
                        // Handle Enter key
                        messageInput.addEventListener('keypress', function(e) {
                            if (e.key === 'Enter') {
                                sendMessage();
                            }
                        });
                        
                        // Auto-connect on load
                        connect();
                    </script>
                </body>
                </html>
                """);
    }
}
