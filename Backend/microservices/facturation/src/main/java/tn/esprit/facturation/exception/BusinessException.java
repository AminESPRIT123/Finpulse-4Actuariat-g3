package tn.esprit.facturation.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/** 409 : règle métier violée (facture déjà émise, partenaire inactif...) */
@ResponseStatus(HttpStatus.CONFLICT)
public class BusinessException extends RuntimeException {
    public BusinessException(String message) { super(message); }
}
