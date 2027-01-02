import { test, expect } from "@playwright/test";
import { readFileSync } from "node:fs";
import { resolve } from "node:path";

function secret(name) {
  const lines = readFileSync(resolve("..", ".env"), "utf8").split(/\r?\n/);
  const line = lines.find((entry) => entry.startsWith(name + "="));
  if (!line)
    throw new Error(
      "Initialiser LostLoop avant les tests : variable manquante " + name,
    );
  return line.slice(name.length + 1);
}
async function login(page, username, password) {
  await page.goto("/");
  await page.getByRole("button", { name: "Se connecter", exact: true }).click();
  await page.locator("#username").fill(username);
  await page.locator("#password").fill(password);
  await page.locator("#kc-login").click();
  await expect(
    page.getByRole("heading", { level: 1, name: "Objets du campus" }),
  ).toBeVisible();
}
async function declare(page, type, description, location) {
  await page
    .getByRole("button", { name: "Déclarer un objet", exact: true })
    .click();
  const dialog = page.getByRole("dialog");
  await dialog.getByLabel("Je déclare un objet").selectOption(type);
  await dialog
    .getByLabel("Catégorie", { exact: true })
    .selectOption("Téléphone");
  await dialog.getByLabel("Description", { exact: true }).fill(description);
  await dialog.getByLabel("Lieu sur le campus").fill(location);
  const saved = page.waitForResponse(
    (r) =>
      r.url().endsWith("/api/declarations") && r.request().method() === "POST",
  );
  await dialog.getByRole("button", { name: "Publier ma déclaration" }).click();
  const reply = await saved;
  expect(reply.status()).toBe(201);
  const data = await reply.json();
  await expect(dialog).not.toBeVisible();
  return data;
}
function claimCard(page, id) {
  return page
    .locator("article")
    .filter({ has: page.getByText("RÉCLAMATION #" + id, { exact: true }) });
}

test("student and manager complete a restitution with real services", async ({
  browser,
  page,
}) => {
  test.setTimeout(180000);
  const marker = String(Date.now());
  await login(page, "salim", secret("STUDENT_PASSWORD"));
  const lost = await declare(
    page,
    "PERDU",
    "Téléphone perdu navigateur " + marker,
    "Bibliothèque test " + marker,
  );
  const found = await declare(
    page,
    "TROUVE",
    "Téléphone trouvé navigateur " + marker,
    "Bibliothèque test " + marker,
  );
  await page
    .getByRole("navigation")
    .getByRole("button", { name: "Correspondances" })
    .click();
  await page.getByLabel("Mon objet perdu").selectOption(String(lost.id));
  await page.getByRole("button", { name: "Chercher", exact: true }).click();
  const match = page
    .locator("article")
    .filter({
      has: page.getByText("OBJET TROUVÉ #" + found.id, { exact: true }),
    });
  await match
    .getByRole("button", { name: "Cet objet semble être le mien" })
    .click();
  await page
    .getByLabel("Ma preuve de propriété")
    .fill("Preuve fictive du test navigateur " + marker);
  const claimSaved = page.waitForResponse(
    (r) => r.url().endsWith("/api/claims") && r.request().method() === "POST",
  );
  await page.getByRole("button", { name: "Envoyer ma réclamation" }).click();
  const claimReply = await claimSaved;
  expect(claimReply.status()).toBe(201);
  const claim = await claimReply.json();
  await expect(claimCard(page, claim.id)).toContainText(
    "Preuve fictive du test navigateur " + marker,
  );
  await expect(
    page.getByRole("button", { name: "Examiner et décider" }),
  ).toHaveCount(0);

  const managerContext = await browser.newContext({
    baseURL: process.env.E2E_BASE_URL || "http://localhost:8088",
  });
  const manager = await managerContext.newPage();
  try {
    await login(manager, "gestionnaire", secret("MANAGER_PASSWORD"));
    await manager
      .getByRole("navigation")
      .getByRole("button", { name: "Réclamations", exact: true })
      .click();
    await claimCard(manager, claim.id)
      .getByRole("button", { name: "Examiner et décider" })
      .click();
    await manager
      .getByLabel("Motif de la décision")
      .fill("Preuve fictive vérifiée pendant le test automatisé");
    await manager
      .getByRole("button", { name: "Enregistrer la décision" })
      .click();
    await claimCard(manager, claim.id)
      .getByRole("button", { name: "Préparer la restitution" })
      .click();
    await manager
      .getByLabel("Date et heure")
      .fill(new Date(Date.now() + 86400000).toISOString().slice(0, 16));
    await manager.getByLabel("Point de remise").fill("Accueil test navigateur");
    const returnSaved = manager.waitForResponse(
      (r) =>
        r.url().includes("/api/returns?") && r.request().method() === "POST",
    );
    await manager
      .getByRole("button", { name: "Confirmer le rendez-vous" })
      .click();
    const returnReply = await returnSaved;
    expect(returnReply.status()).toBe(201);
    const appointment = await returnReply.json();
    const card = manager
      .locator("article")
      .filter({
        has: manager.getByText("RESTITUTION #" + appointment.id, {
          exact: true,
        }),
      });
    await card
      .getByRole("button", { name: "Confirmer la remise", exact: true })
      .click();
    await manager.getByRole("checkbox").check();
    await manager
      .getByRole("button", { name: "L’objet a bien été remis" })
      .click();
    await expect(card).toContainText("Remise confirmée");
    await page
      .getByRole("navigation")
      .getByRole("button", { name: "Restitutions", exact: true })
      .click();
    await page.getByRole("button", { name: "Actualiser", exact: true }).click();
    const studentCard = page
      .locator("article")
      .filter({
        has: page.getByText("RESTITUTION #" + appointment.id, { exact: true }),
      });
    await expect(studentCard).toContainText("Remise confirmée");
    await expect(
      studentCard.getByRole("button", {
        name: "Confirmer la remise",
        exact: true,
      }),
    ).toHaveCount(0);
    await page.setViewportSize({ width: 390, height: 844 });
    expect(
      await page.evaluate(
        () => document.documentElement.scrollWidth <= window.innerWidth,
      ),
    ).toBe(true);
  } finally {
    await managerContext.close();
  }
});
