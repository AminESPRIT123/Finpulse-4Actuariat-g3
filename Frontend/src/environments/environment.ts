/**
 * Configuration du front FINPULSE.
 *
 * auth.mode :
 *  - 'dev'      : pas de Keycloak, utilisateur de démonstration (rôle modifiable dans la barre du haut)
 *  - 'keycloak' : à activer quand le realm sera prêt (voir src/app/core/auth/README.md)
 */
export const environment = {
  auth: {
    mode: 'dev' as 'dev' | 'keycloak',
    keycloak: {
      url: 'http://localhost:8180', // à confirmer avec Med Amin (realm Keycloak)
      realm: 'finpulse',
      clientId: 'finpulse-front',
    },
  },
};
