package iwish.server;

import java.util.List;

/** Server settings read from the command line: --headless, --port N, --db DIR. */
public record ServerConfig(boolean headless, int port, String dbDir) {

    public static ServerConfig parse(List<String> args) {
        boolean headless = false;
        int port = 5005;
        String dbDir = "iwishdb";

        for (int i = 0; i < args.size(); i++) {
            String arg = args.get(i);
            switch (arg) {
                case "--headless" -> headless = true;
                case "--port" -> port = parsePort(valueAfter(args, i++));
                case "--db" -> dbDir = valueAfter(args, i++);
                default -> throw new IllegalArgumentException("Unknown option: " + arg);
            }
        }
        return new ServerConfig(headless, port, dbDir);
    }

    private static String valueAfter(List<String> args, int i) {
        if (i + 1 >= args.size()) {
            throw new IllegalArgumentException("Missing value for " + args.get(i));
        }
        return args.get(i + 1);
    }

    private static int parsePort(String text) {
        int port = Integer.parseInt(text);
        if (port < 1 || port > 65535) {
            throw new IllegalArgumentException("Port must be 1-65535, got " + port);
        }
        return port;
    }
}
