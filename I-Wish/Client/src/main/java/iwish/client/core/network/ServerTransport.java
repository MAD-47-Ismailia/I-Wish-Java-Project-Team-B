package iwish.client.core.network;

import iwish.common.protocol.Request;
import iwish.common.protocol.Response;


public interface ServerTransport {

    Response send(Request request);

    void connect();

    void close();

    boolean isConnected();
}
