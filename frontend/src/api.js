export class ApiError extends Error {
  constructor(status, message) {
    super(message);
    this.status = status;
  }
}

export async function api(
  auth,
  path,
  { method = "GET", body, headers = {} } = {},
) {
  if (!auth?.authenticated)
    throw new ApiError(401, "Connecte-toi pour continuer.");
  try {
    await auth.updateToken(30);
  } catch {
    throw new ApiError(401, "Ta session a expiré. Reconnecte-toi.");
  }
  const response = await fetch("/api" + path, {
    method,
    credentials: "omit",
    signal: AbortSignal.timeout(12000),
    headers: {
      Accept: "application/json",
      Authorization: "Bearer " + auth.token,
      ...(body !== undefined ? { "Content-Type": "application/json" } : {}),
      ...headers,
    },
    ...(body !== undefined ? { body: JSON.stringify(body) } : {}),
  });
  const text = await response.text();
  let data;
  try {
    data = text ? JSON.parse(text) : null;
  } catch {
    data = null;
  }
  if (!response.ok) {
    const defaults = {
      400: "Vérifie les champs du formulaire.",
      401: "Ta session a expiré.",
      403: "Tu ne disposes pas des droits nécessaires.",
      404: "Cet élément est introuvable.",
      409: "Cet élément a déjà été modifié. Actualise la page.",
      503: "Un service est temporairement indisponible. Réessaie dans un instant.",
    };
    throw new ApiError(
      response.status,
      data?.detail || defaults[response.status] || "La demande n’a pas abouti.",
    );
  }
  return data;
}
