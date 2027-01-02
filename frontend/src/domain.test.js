import test from "node:test";
import assert from "node:assert/strict";
import { canEdit, ownLost, filterDeclarations } from "./domain.js";

const items = [
  {
    id: 1,
    auteurId: 101,
    type: "PERDU",
    status: "OUVERT",
    category: "Clés",
    description: "Porte-clés bleu",
    location: "Bibliothèque",
  },
  {
    id: 2,
    auteurId: 102,
    type: "TROUVE",
    status: "OUVERT",
    category: "Sac",
    description: "Sac noir",
    location: "Accueil",
  },
  {
    id: 3,
    auteurId: 101,
    type: "PERDU",
    status: "CLOTURE",
    category: "Clés",
    description: "Clés rendues",
    location: "Accueil",
  },
];
test("matching proposals use only the signed-in student’s open lost objects", () => {
  assert.deepEqual(
    ownLost(items, 101).map((d) => d.id),
    [1],
  );
  assert.deepEqual(ownLost(items, 900), []);
});
test("editing respects ownership and closure even for a manager", () => {
  assert.equal(canEdit(items[0], 102, false), false);
  assert.equal(canEdit(items[0], 101, false), true);
  assert.equal(canEdit(items[0], 900, true), true);
  assert.equal(canEdit(items[2], 900, true), false);
});
test("search combines type, category and case-insensitive location", () => {
  assert.deepEqual(
    filterDeclarations(items, {
      type: "PERDU",
      category: "Clés",
      query: "BIBLIOTHÈQUE",
    }).map((d) => d.id),
    [1],
  );
});
