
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
    public ResponseEntity<String> remoteNotFound(
            FeignException.NotFound e) {

        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body("Entreprise ou facture introuvable : " + e.getMessage());
    }

    // Réponse JSON illisible
    @ExceptionHandler(DecodeException.class)
    public ResponseEntity<String> remoteUnreadable(
            DecodeException e) {

        return ResponseEntity.status(HttpStatus.BAD_GATEWAY)
                .body("Réponse illisible : " + e.getMessage());
    }

    // Erreur de communication avec un microservice distant
    @ExceptionHandler(FeignException.class)
    public ResponseEntity<String> remoteUnavailable(
            FeignException e) {

        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body("Microservice Entreprise ou Facturation indisponible : "
                        + e.getMessage());
    }
}
