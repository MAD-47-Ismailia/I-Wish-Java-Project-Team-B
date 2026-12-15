package iwish.server.features.contribution.handler;

import iwish.common.contribution.ContributeRequest;
import iwish.common.protocol.ErrorCode;
import iwish.common.protocol.Request;
import iwish.common.protocol.Response;
import iwish.server.core.net.ClientHandler;
import iwish.server.core.net.RequestHandler;
import iwish.server.features.contribution.application.ContributionReceipt;
import iwish.server.features.contribution.application.CreateContributionCommand;
import iwish.server.features.contribution.application.CreateContributionUseCase;
import iwish.server.features.contribution.domain.ContributionError;
import iwish.server.features.contribution.domain.ContributionException;
import java.util.Objects;

public final class CreateContributionHandler implements RequestHandler {

    private final CreateContributionUseCase useCase;

    public CreateContributionHandler(CreateContributionUseCase useCase) {
        this.useCase = Objects.requireNonNull(useCase, "useCase");
    }

    @Override
    public Response handle(Request request, ClientHandler session) {
        if (!(request.getPayload() instanceof ContributeRequest payload) || payload.amount() == null) {
            return Response.error(request.getType(), request.getRequestId(),
                    ErrorCode.VALIDATION_FAILED, "Malformed request");
        }
        try {
            ContributionReceipt receipt = useCase.execute(
                    new CreateContributionCommand(session.getUserId(), payload.wishItemId(), payload.amount()));
            return Response.ok(request.getType(), request.getRequestId(), receipt.itemFullyFunded());
        } catch (ContributionException e) {
            return Response.error(request.getType(), request.getRequestId(), toErrorCode(e.error()), e.getMessage());
        }
    }

    static ErrorCode toErrorCode(ContributionError error) {
        switch (error) {
            case ITEM_NOT_FOUND:
                return ErrorCode.NOT_FOUND;
            case NOT_FRIENDS:
                return ErrorCode.NOT_FRIENDS;
            case ITEM_NOT_OPEN:
                return ErrorCode.ITEM_NOT_OPEN;
            case EXCEEDS_REMAINING:
                return ErrorCode.AMOUNT_EXCEEDS_REMAINING;
            default:
                return ErrorCode.VALIDATION_FAILED;
        }
    }
}
