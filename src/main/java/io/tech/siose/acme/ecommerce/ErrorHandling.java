package io.tech.siose.acme.ecommerce;

import io.tech.siose.acme.ecommerce.dealer.NotADealerException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Maps domain errors to RFC 9457 problem details, inside the request (no /error dispatch). */
@RestControllerAdvice
public class ErrorHandling {

    @ExceptionHandler(NotADealerException.class)
    ProblemDetail notADealer(NotADealerException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.FORBIDDEN, "Not a dealer: " + e.getMessage());
    }

    @ExceptionHandler(IllegalArgumentException.class)
    ProblemDetail badRequest(IllegalArgumentException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, e.getMessage());
    }
}
