// UI contract tests with explicit OIDC/API test doubles. The separate journey
// test exercises real Keycloak, PostgreSQL, Feign and Kafka after Compose starts.
import { test, expect } from "@playwright/test";

async function testEnvironment(page, manager = false) {
  const state = { nonce: "", created: null, decision: null, completed: false };
  const declarations = [
    {
      id: 41,
      auteurId: 101,
      type: "PERDU",
      category: "Téléphone",
      description: "Téléphone — fixture UI",
      location: "Bibliothèque",
      date: "2027-01-02",
      status: "OUVERT",
      version: 0,
    },
    {
      id: 42,
      auteurId: 102,
      type: "TROUVE",
      category: "Téléphone",
      description: "Objet trouvé — fixture UI",
      location: "Bibliothèque",
      date: "2027-01-02",
      status: "OUVERT",
      version: 0,
    },
  ];
  const claims = [
    {
      id: 7,
      lostId: 41,
      foundId: 42,
      demandeurId: 101,
      proof: "Preuve fictive de test UI",
      decision: "EN_ATTENTE",
    },
  ];
  const returns = [];
  await page.route("**/app-config.json", (route) =>
    route.fulfill({
      json: {
        keycloakUrl: new URL(route.request().url()).origin + "/test-oidc",
        realm: "lostloop",
        clientId: "test-ui",
      },
    }),
  );
  await page.route("**/test-oidc/**", async (route) => {
    const url = new URL(route.request().url());
    if (url.pathname.endsWith("/auth")) {
      state.nonce = url.searchParams.get("nonce");
      const redirect = new URL(url.searchParams.get("redirect_uri"));
      redirect.searchParams.set("state", url.searchParams.get("state"));
      redirect.searchParams.set("code", "fixture-code");
      await route.fulfill({
        status: 302,
        headers: { Location: redirect.href },
      });
    } else if (url.pathname.endsWith("/token")) {
      const now = Math.floor(Date.now() / 1000);
      const payload = {
        sub: "fixture-user",
        uid: manager ? 900 : 101,
        preferred_username: manager ? "gestionnaire" : "salim",
        nonce: state.nonce,
        iat: now,
        exp: now + 600,
        session_state: "fixture-session",
        realm_access: { roles: [manager ? "GESTIONNAIRE" : "ETUDIANT"] },
      };
      const jwt =
        Buffer.from(JSON.stringify({ alg: "RS256", typ: "JWT" })).toString(
          "base64url",
        ) +
        "." +
        Buffer.from(JSON.stringify(payload)).toString("base64url") +
        ".fixture-signature";
      await route.fulfill({
        json: {
          access_token: jwt,
          id_token: jwt,
          refresh_token: jwt,
          expires_in: 600,
          token_type: "Bearer",
        },
      });
    } else await route.fulfill({ json: {} });
  });
  await page.route("**/api/**", async (route) => {
    const request = route.request();
    const url = new URL(request.url());
    const path = url.pathname;
    const method = request.method();
    let json = [];
    if (!request.headers().authorization?.startsWith("Bearer "))
      return route.fulfill({ status: 401 });
    if (path === "/api/declarations" && method === "GET") json = declarations;
    if (path === "/api/declarations" && method === "POST") {
      state.created = request.postDataJSON();
      json = {
        ...state.created,
        id: 43,
        auteurId: 101,
        status: "OUVERT",
        version: 0,
      };
      declarations.push(json);
    }
    if (path === "/api/claims" && method === "GET") json = claims;
    if (path.endsWith("/decision")) {
      state.decision = request.postDataJSON();
      Object.assign(claims[0], state.decision);
      json = claims[0];
    }
    if (path === "/api/returns" && method === "GET") json = returns;
    if (path === "/api/returns" && method === "POST") {
      json = {
        id: 8,
        claimId: 7,
        foundId: 42,
        lostId: 41,
        demandeurId: 101,
        pointAccueil: url.searchParams.get("pointAccueil"),
        slot: url.searchParams.get("slot"),
        status: "PLANIFIE",
      };
      returns.push(json);
    }
    if (path.endsWith("/complete")) {
      state.completed = true;
      returns[0].status = "TERMINE";
      returns[0].dateRemise = "2027-01-03T10:00:00";
      json = returns[0];
    }
    await route.fulfill({
      status: method === "POST" && !path.includes("matches") ? 201 : 200,
      json,
    });
  });
  await page.goto("/");
  await page.getByRole("button", { name: "Se connecter", exact: true }).click();
  await expect(
    page.getByRole("heading", { level: 1, name: "Objets du campus" }),
  ).toBeVisible();
  return state;
}

test("student UI sends declaration fields and keeps manager actions hidden — test doubles", async ({
  page,
}) => {
  const state = await testEnvironment(page);
  await expect(
    page.getByRole("button", { name: "Modifier", exact: true }),
  ).toHaveCount(1);
  await page
    .getByRole("button", { name: "Déclarer un objet", exact: true })
    .click();
  const dialog = page.getByRole("dialog");
  await dialog
    .getByLabel("Description", { exact: true })
    .fill("Objet de test navigateur");
  await dialog.getByLabel("Lieu sur le campus").fill("Accueil test");
  await dialog.getByRole("button", { name: "Publier ma déclaration" }).click();
  await expect(dialog).not.toBeVisible();
  expect(state.created.description).toBe("Objet de test navigateur");
  expect(state.created.type).toBe("PERDU");
  expect(state.created).not.toHaveProperty("auteurId");
  await page
    .getByRole("navigation")
    .getByRole("button", { name: "Mes réclamations", exact: true })
    .click();
  await expect(
    page.getByText("Preuve fictive de test UI", { exact: true }),
  ).toBeVisible();
  await expect(
    page.getByRole("button", { name: "Examiner et décider" }),
  ).toHaveCount(0);
  await page.setViewportSize({ width: 390, height: 844 });
  expect(
    await page.evaluate(
      () => document.documentElement.scrollWidth <= window.innerWidth,
    ),
  ).toBe(true);
});

test("manager UI requires a decision reason and physical handover confirmation — test doubles", async ({
  page,
}) => {
  const state = await testEnvironment(page, true);
  await page
    .getByRole("navigation")
    .getByRole("button", { name: "Réclamations", exact: true })
    .click();
  await page.getByRole("button", { name: "Examiner et décider" }).click();
  await page
    .getByLabel("Motif de la décision")
    .fill("Preuve fictive contrôlée");
  await page.getByRole("button", { name: "Enregistrer la décision" }).click();
  await page.getByRole("button", { name: "Préparer la restitution" }).click();
  expect(state.decision.decision).toBe("ACCEPTEE");
  await page.getByLabel("Date et heure").fill("2027-01-03T10:00");
  await page.getByLabel("Point de remise").fill("Accueil test");
  await page.getByRole("button", { name: "Confirmer le rendez-vous" }).click();
  await page
    .getByRole("button", { name: "Confirmer la remise", exact: true })
    .click();
  const checkbox = page.getByRole("checkbox");
  await expect(checkbox).not.toBeChecked();
  await checkbox.check();
  await page.getByRole("button", { name: "L’objet a bien été remis" }).click();
  await expect(
    page.getByText("Remise confirmée", { exact: true }),
  ).toBeVisible();
  expect(state.completed).toBe(true);
});
