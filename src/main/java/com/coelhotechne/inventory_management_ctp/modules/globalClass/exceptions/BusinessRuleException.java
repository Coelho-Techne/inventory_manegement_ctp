package com.coelhotechne.inventory_management_ctp.modules.globalClass.exceptions;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.ErrorResponseException;

//Requisicao valida, mas recusada por uma regra de negocio (ex.: estoque insuficiente)
public class BusinessRuleException extends ErrorResponseException {
    public BusinessRuleException(String detail) {
        super(HttpStatus.UNPROCESSABLE_CONTENT, buildProblemDetail(detail), null);
    }

    private static ProblemDetail buildProblemDetail(String detail) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.UNPROCESSABLE_CONTENT, detail);
        pd.setTitle("Business rule violation");
        return pd;
    }
}
