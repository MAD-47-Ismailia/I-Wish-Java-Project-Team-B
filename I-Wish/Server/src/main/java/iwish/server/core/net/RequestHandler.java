package iwish.server.core.net;

import iwish.common.protocol.Request;
import iwish.common.protocol.Response;


@FunctionalInterface
public interface RequestHandler {

    Response handle(Request request, ClientHandler session);
}
