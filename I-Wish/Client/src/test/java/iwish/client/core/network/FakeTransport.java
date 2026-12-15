package iwish.client.core.network;

import iwish.common.protocol.MessageType;
import iwish.common.protocol.Request;
import iwish.common.protocol.Response;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

public final class FakeTransport implements ServerTransport {

    public final List<Request> sent = new ArrayList<>();
    private final Map<MessageType, Function<Request, Response>> answers = new EnumMap<>(MessageType.class);

    public FakeTransport on(MessageType type, Function<Request, Response> answer) {
        answers.put(type, answer);
        return this;
    }

    public List<Request> sent(MessageType type) {
        return sent.stream().filter(request -> request.getType() == type).toList();
    }

    @Override
    public Response send(Request request) {
        sent.add(request);
        return answers.getOrDefault(request.getType(), r -> Response.ok(r.getType(), r.getRequestId())).apply(request);
    }

    @Override
    public void connect() {
    }

    @Override
    public void close() {
    }

    @Override
    public boolean isConnected() {
        return true;
    }
}
