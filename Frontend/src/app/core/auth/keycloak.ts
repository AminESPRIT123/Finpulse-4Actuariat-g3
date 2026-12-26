import Keycloak from 'keycloak-js';
import { environment } from '../../../environments/environment';

/** Client Keycloak unique, initialisé dans main.ts avant le démarrage d'Angular. */
export const keycloak = new Keycloak(environment.auth.keycloak);

/** Redirige vers la page de connexion si besoin, puis garde le jeton à jour. */
export async function initKeycloak(): Promise<void> {
  if (environment.auth.mode !== 'keycloak') {
    return;
  }
  await keycloak.init({ onLoad: 'login-required', pkceMethod: 'S256', checkLoginIframe: false });

  // Le jeton dure peu de temps : on le renouvelle avant son expiration
  setInterval(() => keycloak.updateToken(90).catch(() => keycloak.login()), 30_000);
}
