# Authentification FINPULSE (préparée pour Keycloak)

Aujourd'hui le front tourne en **mode `dev`** (`src/environments/environment.ts`) :
utilisateur de démonstration, rôle **ADMIN** ou **COLLABORATEUR** choisi dans la barre du haut,
aucun jeton envoyé.

Tous les écrans passent déjà par :

| Élément | Rôle |
|---|---|
| `AuthService` | utilisateur courant, `isAdmin()`, `hasRole()`, `token()` |
| `authInterceptor` | ajoute `Authorization: Bearer <jwt>` aux appels du Gateway |
| `roleGuard` | réserve une route à des rôles (`data: { roles: ['ADMIN'] }`) |
| `CompanyContext` | entreprise courante (prendra le claim `companyId` du JWT) |

## Activer Keycloak (quand le realm est prêt)

1. Installer l'adaptateur :
   ```powershell
   npm install keycloak-js keycloak-angular
   ```
2. Dans Keycloak : realm `finpulse`, client public `finpulse-front`
   (Valid redirect URI `http://localhost:4200/*`, Web origin `http://localhost:4200`),
   rôles de realm `ADMIN` et `COLLABORATEUR`, et un mapper d'attribut utilisateur `companyId` → claim `companyId`.
3. Dans `app.config.ts`, ajouter `provideKeycloak({ config: environment.auth.keycloak, initOptions: { onLoad: 'login-required', pkceMethod: 'S256' } })`.
4. Dans `AuthService`, remplir `user` depuis `keycloak.tokenParsed` et renvoyer `keycloak.token` dans `token()`
   (le mapping exact est décrit en commentaire dans le fichier).
5. Passer `environment.auth.mode` à `'keycloak'`.

Les écrans n'ont rien à changer : ils lisent déjà `auth.isAdmin()` et `CompanyContext`.

## Droits appliqués dans l'interface

| Action | ADMIN | COLLABORATEUR |
|---|---|---|
| Créer / modifier / supprimer une entreprise, paramètres financiers | ✔ | lecture seule |
| Créer un partenaire | ✔ | ✔ |
| Factures, règlements, mouvements de trésorerie | ✔ | ✔ |
| Prendre en charge / résoudre une alerte | ✔ | ✔ |
| Supprimer une alerte ou une notification | ✔ | — |

> Le contrôle réel doit aussi être fait **côté Gateway / microservices** (JWT + rôles) :
> masquer un bouton ne protège pas une API.
