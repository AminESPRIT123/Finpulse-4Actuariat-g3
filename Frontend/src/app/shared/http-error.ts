import { HttpErrorResponse } from '@angular/common/http';

/** Transforme une erreur HTTP (Spring, Gateway, réseau) en message lisible. */
export function httpErrorMessage(error: unknown): string {
  if (!(error instanceof HttpErrorResponse)) {
    return 'Erreur inattendue.';
  }
  const body = error.error;

  // status 0 (réseau) ou erreur du proxy de « ng serve » (500/502/504 sans corps JSON Spring)
  const proxyFailure = [500, 502, 504].includes(error.status) && !(body && typeof body === 'object');
  if (error.status === 0 || proxyFailure) {
    return 'Impossible de joindre le Gateway (localhost:8087). Vérifiez qu’il est démarré.';
  }

  const message =
    (typeof body === 'string' && body) ||
    body?.message ||
    body?.detail ||
    body?.error ||
    error.message;

  switch (error.status) {
    case 400:
      return `Données invalides : ${message}`;
    case 404:
      return `Introuvable : ${message}`;
    case 409:
      return message;
    case 503:
      return `Service indisponible : ${message}`;
    default:
      return `Erreur ${error.status} : ${message}`;
  }
}
