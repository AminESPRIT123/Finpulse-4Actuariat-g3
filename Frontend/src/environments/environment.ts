/**
 * Configuration du front FINPULSE.
 */
export const environment = {
  auth: {
    mode: 'keycloak' as 'dev' | 'keycloak',
    keycloak: {
      url: 'http://localhost:8180',
      realm: 'finpulse',
      clientId: 'finpulse-front',
    },
  },
};
