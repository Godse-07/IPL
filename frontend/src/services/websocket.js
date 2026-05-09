import SockJS from 'sockjs-client';
import { Client } from '@stomp/stompjs';
import { getToken } from './session';

class WebSocketService {
    constructor() {
        this.client = null;
        this.currentRoomId = null;
        this.connecting = false;
    }

    connect(roomId, onMessageReceived, onErrorReceived, onDisconnect) {
        return new Promise(async (resolve, reject) => {
            try {
                if (this.connecting) {
                    return reject(new Error('WebSocket connection already in progress'));
                }

                this.connecting = true;

                if (this.client) {
                    await this.disconnect();
                }

                const token = getToken();
                const socket = new SockJS('http://localhost:8080/ws-auction');
                this.currentRoomId = roomId;

                this.client = new Client({
                    webSocketFactory: () => socket,
                    reconnectDelay: 5000,
                    connectHeaders: token ? { Authorization: `Bearer ${token}` } : {},
                    onConnect: () => {
                        this.client.subscribe(`/topic/room/${roomId}`, (message) => {
                            if (!message.body) return;
                            try {
                                onMessageReceived(JSON.parse(message.body));
                            } catch {
                                onMessageReceived({ type: 'INFO', message: message.body });
                            }
                        });

                        this.client.subscribe('/user/queue/reply', (message) => {
                            if (!message.body) return;
                            try {
                                onErrorReceived(JSON.parse(message.body));
                            } catch {
                                onErrorReceived({ type: 'ERROR', message: message.body });
                            }
                        });

                        this.connecting = false;
                        resolve();
                    },
                    onStompError: (frame) => {
                        this.connecting = false;
                        reject(frame);
                    },
                    onWebSocketClose: () => {
                        this.connecting = false;
                        if (onDisconnect) onDisconnect();
                    }
                });

                this.client.activate();
            } catch (error) {
                this.connecting = false;
                reject(error);
            }
        });
    }

    async disconnect() {
        if (this.client) {
            await this.client.deactivate();
            this.client = null;
            this.currentRoomId = null;
        }
    }

    sendBid(roomId, playerId, amount, username) {
        if (this.client && this.client.connected) {
            this.client.publish({
                destination: '/app/room.bid',
                body: JSON.stringify({ roomId, playerId, amount, username })
            });
        }
    }
}

export const wsService = new WebSocketService();
