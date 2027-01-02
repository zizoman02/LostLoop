import Keycloak from "keycloak-js";

let initialization;

// One adapter instance, Authorization Code + PKCE. Tokens stay in adapter memory.
export function initializeAuth() {
  if (!initialization) {
    initialization = (async () => {
      const response = await fetch("/app-config.json", { cache: "no-store" });
      if (!response.ok)
        throw new Error("Configuration de connexion indisponible.");
      const config = await response.json();
      const auth = new Keycloak({
        url: config.keycloakUrl,
        realm: config.realm,
        clientId: config.clientId,
      });
      await auth.init({
        pkceMethod: "S256",
        checkLoginIframe: false,
        redirectUri: window.location.origin + "/",
        responseMode: "query",
      });
      return auth;
    })();
  }
  return initialization;
}
