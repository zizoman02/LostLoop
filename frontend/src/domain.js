export const categories = [
  "Téléphone",
  "Clés",
  "Sac",
  "Carte",
  "Ordinateur",
  "Vêtement",
  "Autre",
];
export const isManager = (auth) => Boolean(auth?.hasRealmRole("GESTIONNAIRE"));
export const actorId = (auth) => Number(auth?.tokenParsed?.uid);
export const canEdit = (declaration, uid, manager) =>
  declaration.status === "OUVERT" &&
  (manager || Number(declaration.auteurId) === Number(uid));
export const ownLost = (declarations, uid) =>
  declarations.filter(
    (d) =>
      d.type === "PERDU" &&
      d.status === "OUVERT" &&
      Number(d.auteurId) === Number(uid),
  );
export function filterDeclarations(
  declarations,
  { type = "", query = "", category = "" },
) {
  const normalized = query.trim().toLocaleLowerCase("fr");
  return declarations
    .filter(
      (d) =>
        (!type || d.type === type) &&
        (!category || d.category === category) &&
        (!normalized ||
          [d.description, d.category, d.location]
            .join(" ")
            .toLocaleLowerCase("fr")
            .includes(normalized)),
    )
    .sort((a, b) => b.id - a.id);
}
export function label(value) {
  return (
    {
      OUVERT: "En recherche",
      CLOTURE: "Restitué",
      EN_ATTENTE: "À examiner",
      ACCEPTEE: "Acceptée",
      REFUSEE: "Refusée",
      PLANIFIE: "À remettre",
      TERMINE: "Remise confirmée",
      PERDU: "Perdu",
      TROUVE: "Trouvé",
      POTENTIAL: "Correspondance possible",
    }[value] || value
  );
}
export function dateLabel(value, time = false) {
  if (!value) return "—";
  return new Intl.DateTimeFormat("fr-FR", {
    day: "numeric",
    month: "short",
    year: "numeric",
    ...(time ? { hour: "2-digit", minute: "2-digit" } : {}),
  }).format(new Date(value));
}
