package com.coelhotechne.inventory_management_ctp.modules.globalClass.icp;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.ErrorResponseException;

//503 com Retry-After: a LCR da AC nao pode ser baixada agora e nao ha copia recente
public class RevocationUnavailableException extends ErrorResponseException {
    public RevocationUnavailableException(String detail, long retryAfterSeconds) {
        super(HttpStatus.SERVICE_UNAVAILABLE, ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE, detail), null);
        getHeaders().set(HttpHeaders.RETRY_AFTER, String.valueOf(Math.max(1, retryAfterSeconds)));
    }
}
