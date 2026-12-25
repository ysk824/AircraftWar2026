import com.sun.net.httpserver.HttpServer;
import java.io.*;
import java.net.*;
import java.nio.file.*;
import java.util.*;
import static java.nio.charset.StandardCharsets.UTF_8;

public class BattleServer {
    private static Player waiting;
    private static final Path file = Path.of("ranks.tsv");
    private static final List<Entry> ranks = new ArrayList<>();
    record Entry(String name, int score) {}

    private static synchronized String board() {
        StringBuilder text = new StringBuilder();
        for (Entry e : ranks) text.append(e.name).append('\t').append(e.score).append('\n');
        return text.toString();
    }

    private static synchronized boolean save(Player a, Player b) {
        ranks.add(new Entry(a.name, a.score));
        ranks.add(new Entry(b.name, b.score));
        ranks.sort(Comparator.comparingInt(Entry::score).reversed());
        if (ranks.size() > 20) ranks.subList(20, ranks.size()).clear();
        try {
            Path tmp = Files.writeString(Path.of("ranks.tmp"), board());
            Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
            return true;
        } catch (IOException e) {
            e.printStackTrace();
            return false;
        }
    }

    static class Player {
        final Socket socket;
        final PrintWriter out;
        final String name;
        volatile Match match;
        int score;
        boolean dead;

        Player(Socket socket, String name) throws IOException {
            this.socket = socket;
            this.name = name;
            out = new PrintWriter(socket.getOutputStream(), true, UTF_8);
        }

        void send(String line) { out.println(line); }
        void close() {
            try { socket.close(); } catch (IOException ignored) {}
        }
    }

    static class Match {
        final Player a, b;
        boolean ended;

        Match(Player a, Player b) {
            this.a = a;
            this.b = b;
        }

        synchronized void receive(Player p, String line) throws IOException {
            if (ended || p.dead) return;
            String[] parts = line.split(" ", 2);
            if (parts.length != 2 || !Set.of("SCORE", "DEAD").contains(parts[0]))
                throw new IOException("Invalid command");
            int score = Integer.parseInt(parts[1]);
            if (score < p.score) throw new IOException("Invalid score");
            p.score = score;
            p.dead = parts[0].equals("DEAD");
            (p == a ? b : a).send(line);
            if (a.dead && b.dead) {
                ended = true;
                boolean saved = save(a, b);
                result(a, b, saved);
                result(b, a, saved);
                a.close();
                b.close();
            }
        }

        void result(Player me, Player other, boolean saved) {
            String verdict = me.score == other.score ? "平局" : me.score > other.score ? "胜利" : "惜败";
            me.send("END " + me.score + " " + other.score + " " + verdict + (saved ? "" : "（榜单未写入磁盘）"));
        }

        synchronized void leave(Player p) {
            if (ended) return;
            ended = true;
            Player other = p == a ? b : a;
            other.send("LEFT");
            other.close();
        }
    }

    private static synchronized void join(Player p) {
        if (waiting == null) {
            waiting = p;
            p.send("WAIT");
        } else {
            Player first = waiting;
            waiting = null;
            Match match = new Match(first, p);
            synchronized (match) {
                first.match = p.match = match;
                first.send("START " + p.name);
                p.send("START " + first.name);
            }
        }
    }

    private static void handle(Socket socket) {
        Player p = null;
        try (socket) {
            socket.setSoTimeout(20000);
            socket.setTcpNoDelay(true);
            BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream(), UTF_8));
            String name = in.readLine();
            if (name == null || !name.matches("[\\p{L}\\p{N}_-]{1,12}")) return;
            p = new Player(socket, name);
            join(p);
            String line;
            while ((line = in.readLine()) != null) {
                if (line.equals("PING")) p.send("PONG");
                else if (p.match != null) p.match.receive(p, line);
            }
        } catch (IOException | NumberFormatException e) {
            if (!socket.isClosed() || p == null) System.err.println(e);
        } finally {
            synchronized (BattleServer.class) {
                if (waiting == p) waiting = null;
            }
            if (p != null && p.match != null) p.match.leave(p);
        }
    }

    public static void main(String[] args) throws IOException {
        if (Files.exists(file)) {
            for (String row : Files.readAllLines(file)) {
                String[] fields = row.split("\t");
                ranks.add(new Entry(fields[0], Integer.parseInt(fields[1])));
            }
        }
        try (ServerSocket tcp = new ServerSocket(8888)) {
            HttpServer http = HttpServer.create(new InetSocketAddress(18080), 0);
            http.createContext("/api/ranks", exchange -> {
                try (exchange) {
                    byte[] body = board().getBytes(UTF_8);
                    exchange.getResponseHeaders().set("Content-Type", "text/plain; charset=utf-8");
                    exchange.sendResponseHeaders(200, body.length);
                    exchange.getResponseBody().write(body);
                }
            });
            http.start();
            System.out.println("Battle TCP 8888 | Ranking HTTP 18080");
            while (true) {
                Socket client = tcp.accept();
                new Thread(() -> handle(client)).start();
            }
        }
    }
}
