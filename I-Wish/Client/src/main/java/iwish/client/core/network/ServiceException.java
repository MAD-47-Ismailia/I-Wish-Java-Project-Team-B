package iwish.client.core.network;

import iwish.common.protocol.ErrorCode;


public final class ServiceException extends RuntimeException {

    private final ErrorCode errorCode;
    private final boolean connectionError;

    public ServiceException(ErrorCode errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
        this.connectionError = false;
    }

    public ServiceException(String message, Throwable cause) {
        super(message, cause);
        this.errorCode = null;
        this.connectionError = true;
    }

    public ServiceException(String message) {
        super(message);
        this.errorCode = null;
        this.connectionError = true;
    }

    public ErrorCode getErrorCode() {
        return errorCode;
    }

    public boolean isConnectionError() {
        return connectionError;
    }
}
