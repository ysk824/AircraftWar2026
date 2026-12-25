package edu.hitsz.aircraftwar2026;

import java.io.*;
import java.net.*;
import java.util.concurrent.*;
import java.util.function.Consumer;
import static java.nio.charset.StandardCharsets.UTF_8;

final class BattleClient {
    private final Socket socket = new Socket();
    private final ScheduledExecutorService writer = Executors.newSingleThreadScheduledExecutor();
    private PrintWriter out;

    void connect(String host, String name, Consumer<String> listener) {
        new Thread(() -> {
            try (Socket connection = socket) {
                connection.connect(new InetSocketAddress(host, 8888), 5000);
                connection.setSoTimeout(20000);
                connection.setTcpNoDelay(true);
                out = new PrintWriter(new OutputStreamWriter(connection.getOutputStream(), UTF_8), true);
                out.println(name);
                writer.scheduleAtFixedRate(() -> out.println("PING"), 5, 5, TimeUnit.SECONDS);
                BufferedReader in = new BufferedReader(new InputStreamReader(connection.getInputStream(), UTF_8));
                String line;
                while ((line = in.readLine()) != null) {
                    if (!line.equals("PONG")) listener.accept(line);
                    if (line.startsWith("END ") || line.equals("LEFT")) return;
                }
            } catch (IOException | RejectedExecutionException ignored) {
                // 主动退出和网络中断都需要清理连接。
            } finally {
                writer.shutdownNow();
            }
            listener.accept("ERROR");
        }, "battle-reader").start();
    }

    void send(String line) {
        try {
            writer.execute(() -> out.println(line));
        } catch (RejectedExecutionException ignored) {
            // 断开连接时最后一帧可能还在绘制。
        }
    }

    void close() {
        writer.shutdownNow();
        new Thread(() -> {
            try { socket.close(); } catch (IOException ignored) {}
        }).start();
    }

    static String ranking(String host) throws IOException {
        HttpURLConnection http = (HttpURLConnection) new URL("http", host, 18080, "/api/ranks").openConnection();
        http.setConnectTimeout(5000);
        http.setReadTimeout(5000);
        http.setInstanceFollowRedirects(false);
        try (BufferedReader in = new BufferedReader(new InputStreamReader(http.getInputStream(), UTF_8))) {
            StringBuilder list = new StringBuilder();
            String row;
            int i = 0;
            while ((row = in.readLine()) != null && i < 20) {
                String[] fields = row.split("\t");
                if (fields.length != 2) throw new IOException();
                list.append(++i).append(".   ").append(fields[0]).append("      ").append(fields[1]).append(" 分\n");
            }
            return i == 0 ? "暂无成绩，完成双人对战后自动上榜。" : list.toString();
        } finally {
            http.disconnect();
        }
    }
}
