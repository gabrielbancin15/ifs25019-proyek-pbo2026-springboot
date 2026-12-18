package org.delcom.ifs25019springbootcashflow.domain.exception;

/**
 * Exception dasar (unchecked) untuk hierarki domain model aplikasi Cashflow.
 */
public class DomainException extends RuntimeException {
    public DomainException(String message) {
        super(message);
    }

    public DomainException(String message, Throwable cause) {
        super(message, cause);
    }
}
