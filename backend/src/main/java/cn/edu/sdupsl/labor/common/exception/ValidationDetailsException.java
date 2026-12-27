package cn.edu.sdupsl.labor.common.exception;

public class ValidationDetailsException extends RuntimeException {

    private final Object details;

    public ValidationDetailsException(String message, Object details) {
        super(message);
        this.details = details;
    }

    public Object getDetails() {
        return details;
    }
}
