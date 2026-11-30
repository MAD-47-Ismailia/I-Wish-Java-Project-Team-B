package iwish.server;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import org.junit.jupiter.api.Test;

class ServerConfigTest {

    @Test
    void parse_allOptions_readsThem() {
        assertEquals(new ServerConfig(true, 6000, "x"),
                ServerConfig.parse(List.of("--headless", "--port", "6000", "--db", "x")));
    }

    @Test
    void parse_badInput_throws() {
        assertThrows(IllegalArgumentException.class, () -> ServerConfig.parse(List.of("--port")));
        assertThrows(IllegalArgumentException.class, () -> ServerConfig.parse(List.of("--port", "70000")));
        assertThrows(IllegalArgumentException.class, () -> ServerConfig.parse(List.of("--prot", "1")));
    }
}
