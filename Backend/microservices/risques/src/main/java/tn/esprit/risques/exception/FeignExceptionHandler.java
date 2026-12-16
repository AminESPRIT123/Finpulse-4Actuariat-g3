
package tn.esprit.risques.exception;

import feign.FeignException;
import feign.codec.DecodeException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class FeignExceptionHandler {

    // Entreprise ou facture introuvable
    @ExceptionHandler(FeignException.NotFound.class)
    public ResponseEntity<String> notFound(FeignException.NotFound e) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body("Entreprise ou facture introuvable");
    }

    @ExceptionHandler(DecodeException.class)
    public ResponseEntity<String> unreadable(DecodeException e) {
        return ResponseEntity.status(HttpStatus.BAD_GATEWAY)
                .body("Réponse illisible : " + e.getMessage());
    }

    @ExceptionHandler(FeignException.class)
    public ResponseEntity<String> other(FeignException e) {
        // status -1 = service injoignable
        if (e.status() >= 400 && e.status() < 500) {
            return ResponseEntity.status(e.status())
                    .body("Erreur du microservice distant : " + e.getMessage());
        }
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body("Microservice Entreprise ou Facturation indisponible");
    }
}
