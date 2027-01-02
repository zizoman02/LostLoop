import { cloneElement, useEffect, useId, useRef, useState } from "react";
import { createRoot } from "react-dom/client";
import { initializeAuth } from "./auth.js";
import { api } from "./api.js";
import {
  actorId,
  canEdit,
  categories,
  dateLabel,
  filterDeclarations,
  isManager,
  label,
  ownLost,
} from "./domain.js";
import Icon from "./Icon.jsx";
import "./styles.css";

function Logo() {
  return (
    <span className="logo">
      <span className="logo-symbol">
        <Icon size={28} />
      </span>
      Lost<span>Loop</span>
      <span className="logo-dot">.</span>
    </span>
  );
}
function Badge({ value }) {
  return (
    <span className={"badge badge-" + value?.toLowerCase()}>
      {label(value)}
    </span>
  );
}
function Empty({ title, children, icon = "search" }) {
  return (
    <div className="empty">
      <span className="empty-icon">
        <Icon name={icon} size={30} />
      </span>
      <h3>{title}</h3>
      <p>{children}</p>
    </div>
  );
}
function Field({ title, children, hint }) {
  const id = useId();
  return (
    <div className="field">
      <label htmlFor={id}>{title}</label>
      {cloneElement(children, {
        id,
        "aria-describedby": hint ? id + "-hint" : undefined,
      })}
      {hint && <small id={id + "-hint"}>{hint}</small>}
    </div>
  );
}
function Modal({ title, children, onClose }) {
  const ref = useRef(null);
  useEffect(() => {
    ref.current.showModal();
  }, []);
  return (
    <dialog
      ref={ref}
      className="modal"
      aria-label={title}
      onCancel={(event) => {
        event.preventDefault();
        onClose();
      }}
    >
      <div className="modal-title">
        <h2>{title}</h2>
        <button className="icon-button" onClick={onClose} aria-label="Fermer">
          <Icon name="close" />
        </button>
      </div>
      {children}
    </dialog>
  );
}
function Form({ onSubmit, children, submit = "Enregistrer" }) {
  const [pending, setPending] = useState(false);
  const [error, setError] = useState("");
  return (
    <form
      onSubmit={async (event) => {
        event.preventDefault();
        if (pending) return;
        setPending(true);
        setError("");
        try {
          await onSubmit(new FormData(event.currentTarget));
        } catch (e) {
          setError(e.message);
        } finally {
          setPending(false);
        }
      }}
    >
      {children}
      {error && (
        <p className="form-error" role="alert">
          {error}
        </p>
      )}
      <button className="button full" disabled={pending}>
        {pending ? "Enregistrement…" : submit}
        <Icon name="arrow" size={18} />
      </button>
    </form>
  );
}
function DeclarationForm({ declaration, save }) {
  const options = [
    ...new Set([...categories, declaration?.category].filter(Boolean)),
  ];
  return (
    <Form
      onSubmit={(form) =>
        save({
          type: form.get("type"),
          category: form.get("category"),
          description: form.get("description"),
          location: form.get("location"),
          date: form.get("date"),
          ...(declaration ? { version: declaration.version } : {}),
        })
      }
      submit={
        declaration ? "Enregistrer les modifications" : "Publier ma déclaration"
      }
    >
      <div className="form-grid">
        <Field title="Je déclare un objet">
          <select
            name="type"
            defaultValue={declaration?.type || "PERDU"}
            disabled={Boolean(declaration)}
          >
            <option value="PERDU">Que j’ai perdu</option>
            <option value="TROUVE">Que j’ai trouvé</option>
          </select>
        </Field>
        <Field title="Catégorie">
          <select
            name="category"
            defaultValue={declaration?.category || categories[0]}
          >
            {options.map((category) => (
              <option key={category}>{category}</option>
            ))}
          </select>
        </Field>
      </div>
      <Field
        title="Description"
        hint="Décris l’objet sans publier de détail confidentiel permettant de prouver sa propriété."
      >
        <textarea
          name="description"
          required
          maxLength={2000}
          rows={4}
          defaultValue={declaration?.description}
          placeholder="Couleur, forme, signes visibles…"
        />
      </Field>
      <div className="form-grid">
        <Field title="Lieu sur le campus">
          <input
            name="location"
            required
            maxLength={200}
            defaultValue={declaration?.location}
            placeholder="Ex. Bibliothèque"
          />
        </Field>
        <Field title="Date">
          <input
            name="date"
            type="date"
            required
            defaultValue={
              declaration?.date || new Date().toLocaleDateString("en-CA")
            }
          />
        </Field>
      </div>
      {declaration && (
        <input type="hidden" name="type" value={declaration.type} />
      )}
    </Form>
  );
}
function DeclarationCard({ declaration: d, onEdit, editable }) {
  const icon =
    {
      Téléphone: "phone",
      Telephone: "phone",
      Clés: "key",
      Sac: "bag",
      Carte: "card",
      Ordinateur: "laptop",
    }[d.category] || "return";
  return (
    <article className="object-card">
      <div className={"object-art art-" + (d.id % 4)}>
        <Icon name={icon} size={62} />
        <Badge value={d.type} />
        {d.status === "CLOTURE" && (
          <span className="closed-stamp">
            <Icon name="check" size={16} /> Restitué
          </span>
        )}
      </div>
      <div className="object-body">
        <div className="eyebrow">
          {d.category} <span>#{d.id}</span>
        </div>
        <h3>{d.description}</h3>
        <p className="meta">
          <Icon name="pin" size={15} />
          {d.location}
        </p>
        <div className="card-footer">
          <span className="meta">
            <Icon name="clock" size={15} />
            {dateLabel(d.date)}
          </span>
          {editable && (
            <button className="text-button" onClick={() => onEdit(d)}>
              Modifier
            </button>
          )}
        </div>
      </div>
    </article>
  );
}
function Landing({ auth, error }) {
  return (
    <div className="landing">
      <header>
        <Logo />
        <span className="campus-label">
          <Icon name="campus" size={18} /> Le campus, en confiance
        </span>
        <button
          className="button"
          disabled={!auth}
          onClick={() => auth.login()}
        >
          Se connecter <Icon name="arrow" size={18} />
        </button>
      </header>
      <main className="landing-main">
        <section>
          <span className="eyebrow light">
            <span className="status-dot" /> Objets perdus & retrouvailles
          </span>
          <h1>
            Retrouvons
            <br />
            ce qui <em>compte.</em>
          </h1>
          <p>
            Un trousseau oublié, un sac égaré, un téléphone retrouvé. LostLoop
            relie les personnes et les objets sur votre campus.
          </p>
          <button
            className="button button-lime"
            disabled={!auth}
            onClick={() => auth.login()}
          >
            Retrouver mon objet <Icon name="arrow" size={20} />
          </button>
          <div className="landing-assurance">
            <Icon name="lock" size={17} /> Preuves privées. Restitutions
            vérifiées.
          </div>
        </section>
        <div className="landing-illustration" aria-hidden="true">
          <div className="orbit orbit-one" />
          <div className="orbit orbit-two" />
          <span className="illustration-label">
            LE BON OBJET. LA BONNE PERSONNE.
          </span>
          <div className="floating-object float-phone">
            <Icon name="phone" size={65} />
            <span>Téléphone</span>
          </div>
          <div className="floating-object float-key">
            <Icon name="key" size={59} />
            <span>Clés</span>
          </div>
          <div className="floating-object float-bag">
            <Icon name="bag" size={68} />
            <span>Sac</span>
          </div>
          <div className="illustration-center">
            <Icon name="loop" size={82} />
          </div>
          <div className="illustration-note">
            <Icon name="check" size={20} /> Une nouvelle chance de se retrouver
          </div>
        </div>
      </main>
      {error && (
        <p className="landing-error" role="alert">
          La connexion est indisponible. Vérifie que les services sont démarrés,
          puis actualise.
        </p>
      )}
      <footer>
        <span>
          01 <strong>Déclare</strong> un objet perdu ou trouvé
        </span>
        <span>
          02 <strong>Retrouve</strong> une correspondance
        </span>
        <span>
          03 <strong>Récupère</strong> ton objet à l’accueil
        </span>
      </footer>
    </div>
  );
}

function Workspace({ auth }) {
  const manager = isManager(auth);
  const uid = actorId(auth);
  const displayName =
    auth.tokenParsed?.given_name ||
    auth.tokenParsed?.preferred_username ||
    (manager ? "Gestionnaire" : "Étudiant #" + uid);
  const [page, setPage] = useState("objects");
  const [data, setData] = useState({
    declarations: [],
    claims: [],
    returns: [],
  });
  const [loading, setLoading] = useState(true);
  const [busy, setBusy] = useState(false);
  const [notice, setNotice] = useState(null);
  const [modal, setModal] = useState(null);
  const [query, setQuery] = useState("");
  const [type, setType] = useState("");
  const [category, setCategory] = useState("");
  const [lostId, setLostId] = useState("");
  const [matches, setMatches] = useState([]);
  const [searched, setSearched] = useState(false);
  const nav = [
    ["objects", "grid", "Objets du campus"],
    ["matches", "search", "Correspondances"],
    ["claims", "claim", manager ? "Réclamations" : "Mes réclamations"],
    ["returns", "return", "Restitutions"],
  ];
  const titles = {
    objects: "Objets du campus",
    matches: "Les bonnes correspondances",
    claims: manager ? "Examiner les réclamations" : "Mes réclamations",
    returns: "Les retrouvailles se préparent",
  };
  const lostOptions = ownLost(data.declarations, uid);
  async function reload() {
    setLoading(true);
    const names = ["declarations", "claims", "returns"];
    const results = await Promise.allSettled(
      names.map((name) => api(auth, "/" + name)),
    );
    setData((old) =>
      Object.fromEntries(
        names.map((name, index) => [
          name,
          results[index].status === "fulfilled"
            ? results[index].value
            : old[name],
        ]),
      ),
    );
    const failed = results.find((result) => result.status === "rejected");
    if (failed) setNotice({ error: true, text: failed.reason.message });
    setLoading(false);
  }
  useEffect(() => {
    reload();
  }, []);
  async function act(task, message) {
    setBusy(true);
    setNotice(null);
    try {
      const result = await task();
      setNotice({ text: message });
      await reload();
      return result;
    } catch (error) {
      setNotice({ error: true, text: error.message });
      throw error;
    } finally {
      setBusy(false);
    }
  }
  async function saveDeclaration(body) {
    const d = modal?.declaration;
    await act(
      () =>
        api(auth, "/declarations" + (d ? "/" + d.id : ""), {
          method: d ? "PATCH" : "POST",
          body,
        }),
      d ? "Déclaration mise à jour." : "Ta déclaration est publiée.",
    );
    setModal(null);
  }
  async function findMatches() {
    if (!lostId) return;
    setBusy(true);
    setNotice(null);
    try {
      setMatches(
        await api(auth, "/matches?lostId=" + lostId, { method: "POST" }),
      );
      setSearched(true);
    } catch (error) {
      setNotice({ error: true, text: error.message });
    } finally {
      setBusy(false);
    }
  }
  const declarationsById = new Map(data.declarations.map((d) => [d.id, d]));
  return (
    <div className="workspace">
      <aside className="sidebar">
        <Logo />
        <div className="sidebar-section">MON CAMPUS</div>
        <nav aria-label="Navigation principale">
          {nav.map(([id, icon, title]) => (
            <button
              key={id}
              aria-label={title}
              className={"nav-item " + (page === id ? "active" : "")}
              onClick={() => setPage(id)}
            >
              <Icon name={icon} />
              {title}
              {id === "claims" &&
                data.claims.filter((c) => c.decision === "EN_ATTENTE").length >
                  0 && (
                  <span className="nav-count">
                    {
                      data.claims.filter((c) => c.decision === "EN_ATTENTE")
                        .length
                    }
                  </span>
                )}
            </button>
          ))}
        </nav>
        <div className="sidebar-note">
          <Icon name="lock" />
          <strong>La confiance d’abord.</strong>
          <p>
            Les preuves de propriété restent privées. L’accueil vérifie chaque
            restitution.
          </p>
        </div>
        <div className="profile">
          <div className="avatar">{displayName.charAt(0).toUpperCase()}</div>
          <div>
            <strong>{displayName}</strong>
            <small>
              {manager ? "Gestionnaire du campus" : "Espace étudiant"}
            </small>
          </div>
          <button
            className="icon-button"
            aria-label="Se déconnecter"
            onClick={() =>
              auth.logout({ redirectUri: window.location.origin + "/" })
            }
          >
            <Icon name="logout" size={18} />
          </button>
        </div>
      </aside>
      <div className="workspace-content">
        <header className="topbar">
          <span className="breadcrumb">
            Campus <span>/</span> {nav.find(([id]) => id === page)[2]}
          </span>
          <span className="campus-label">
            <span className="status-dot" /> Espace sécurisé
          </span>
        </header>
        <main className="content">
          <div className="page-heading">
            <div>
              <span className="eyebrow">
                LOSTLOOP · L’ENTRAIDE AU QUOTIDIEN
              </span>
              <h1>{titles[page]}</h1>
              <p>
                {page === "objects"
                  ? "Un petit geste peut faire de grandes retrouvailles."
                  : page === "matches"
                    ? "Un rapprochement aide à chercher. La preuve permet de décider."
                    : page === "claims"
                      ? "Chaque objet a son histoire. Vérifions la bonne."
                      : "Un rendez-vous à l’accueil, puis une remise confirmée."}
              </p>
            </div>
            <div className="heading-actions">
              <button
                className="icon-button refresh"
                disabled={loading}
                onClick={reload}
                aria-label="Actualiser"
              >
                <Icon name="refresh" />
              </button>
              {page === "objects" && (
                <button
                  className="button"
                  onClick={() => setModal({ kind: "declaration" })}
                >
                  <Icon name="plus" size={18} /> Déclarer un objet
                </button>
              )}
            </div>
          </div>
          {notice && (
            <div
              className={"notice " + (notice.error ? "notice-error" : "")}
              role={notice.error ? "alert" : "status"}
            >
              <span>{notice.text}</span>
              <button
                className="icon-button"
                aria-label="Masquer le message"
                onClick={() => setNotice(null)}
              >
                <Icon name="close" size={18} />
              </button>
            </div>
          )}
          {loading && (
            <p className="loading" role="status">
              Actualisation des informations…
            </p>
          )}
          {page === "objects" && (
            <>
              <section className="stats" aria-label="Vue d’ensemble">
                <div>
                  <span className="stat-icon mint">
                    <Icon name="search" />
                  </span>
                  <div>
                    <strong>
                      {
                        data.declarations.filter(
                          (d) => d.type === "PERDU" && d.status === "OUVERT",
                        ).length
                      }
                    </strong>
                    <span>Objets recherchés</span>
                  </div>
                </div>
                <div>
                  <span className="stat-icon sand">
                    <Icon name="return" />
                  </span>
                  <div>
                    <strong>
                      {
                        data.declarations.filter(
                          (d) => d.type === "TROUVE" && d.status === "OUVERT",
                        ).length
                      }
                    </strong>
                    <span>Objets trouvés</span>
                  </div>
                </div>
                <div>
                  <span className="stat-icon lavender">
                    <Icon name="check" />
                  </span>
                  <div>
                    <strong>
                      {
                        data.declarations.filter(
                          (d) => d.type === "TROUVE" && d.status === "CLOTURE",
                        ).length
                      }
                    </strong>
                    <span>Objets restitués</span>
                  </div>
                </div>
              </section>
              <section className="objects-section">
                <div className="section-heading">
                  <h2>
                    Au fil du campus <span>{data.declarations.length}</span>
                  </h2>
                  <div className="tabs" aria-label="Type d’objet">
                    {[
                      ["", "Tous"],
                      ["PERDU", "Perdus"],
                      ["TROUVE", "Trouvés"],
                    ].map(([value, title]) => (
                      <button
                        key={title}
                        aria-pressed={type === value}
                        className={type === value ? "selected" : ""}
                        onClick={() => setType(value)}
                      >
                        {title}
                      </button>
                    ))}
                  </div>
                </div>
                <div className="filters">
                  <label className="search-field">
                    <Icon name="search" size={19} />
                    <input
                      aria-label="Rechercher un objet ou un lieu"
                      value={query}
                      onChange={(e) => setQuery(e.target.value)}
                      placeholder="Un objet, un lieu, un détail…"
                    />
                  </label>
                  <select
                    aria-label="Filtrer par catégorie"
                    value={category}
                    onChange={(e) => setCategory(e.target.value)}
                  >
                    <option value="">Toutes les catégories</option>
                    {[
                      ...new Set([
                        ...categories,
                        ...data.declarations.map((d) => d.category),
                      ]),
                    ].map((c) => (
                      <option key={c}>{c}</option>
                    ))}
                  </select>
                </div>
                <div className="object-grid">
                  {filterDeclarations(data.declarations, {
                    type,
                    query,
                    category,
                  }).map((d) => (
                    <DeclarationCard
                      key={d.id}
                      declaration={d}
                      editable={canEdit(d, uid, manager)}
                      onEdit={(declaration) =>
                        setModal({ kind: "declaration", declaration })
                      }
                    />
                  ))}
                </div>
                {!loading &&
                  filterDeclarations(data.declarations, {
                    type,
                    query,
                    category,
                  }).length === 0 && (
                    <Empty title="Aucun objet pour le moment">
                      Une déclaration est le premier pas vers les retrouvailles.
                    </Empty>
                  )}
              </section>
            </>
          )}
          {page === "matches" && (
            <>
              <section className="panel matching-search">
                <Icon name="search" size={35} />
                <div>
                  <h2>Partons de ta déclaration</h2>
                  <p>
                    Sélectionne un objet que tu as perdu pour chercher des
                    correspondances.
                  </p>
                </div>
                <select
                  aria-label="Mon objet perdu"
                  value={lostId}
                  onChange={(e) => {
                    setLostId(e.target.value);
                    setSearched(false);
                    setMatches([]);
                  }}
                >
                  <option value="">Choisir un objet perdu</option>
                  {lostOptions.map((d) => (
                    <option key={d.id} value={d.id}>
                      #{d.id} · {d.description}
                    </option>
                  ))}
                </select>
                <button
                  className="button"
                  disabled={!lostId || busy}
                  onClick={findMatches}
                >
                  Chercher <Icon name="arrow" size={18} />
                </button>
              </section>
              {!lostOptions.length && (
                <Empty title="Déclare d’abord ton objet perdu">
                  Tes déclarations ouvertes apparaîtront ici.
                </Empty>
              )}
              {searched && !matches.length && (
                <Empty title="Pas encore de correspondance">
                  Tu peux relancer la recherche après de nouvelles déclarations.
                </Empty>
              )}
              <div className="match-grid">
                {matches.map((m) => {
                  const found = declarationsById.get(m.foundId);
                  return (
                    <article className="panel match-card" key={m.id}>
                      <div className="match-score">
                        <span>Similarité</span>
                        <strong>
                          {m.score}
                          <small>/100</small>
                        </strong>
                        <progress value={m.score} max="100" />
                      </div>
                      <div>
                        <span className="eyebrow">
                          OBJET TROUVÉ #{m.foundId}
                        </span>
                        <h3>{found?.description || "Déclaration trouvée"}</h3>
                        <p className="meta">
                          <Icon name="pin" size={16} />
                          {found?.location || "Consulter la déclaration"}
                        </p>
                        <p>
                          {m.motifs
                            ?.map(
                              (motif) =>
                                ({
                                  "Same category": "Même catégorie",
                                  "Same location": "Même lieu",
                                  "Dates within 7 days": "Dates proches",
                                })[motif] || motif,
                            )
                            .join(" · ")}
                        </p>
                      </div>
                      <div className="match-action">
                        <small>Le score ne prouve pas la propriété.</small>
                        <button
                          className="button button-secondary"
                          onClick={() =>
                            setModal({
                              kind: "claim",
                              lostId: Number(lostId),
                              foundId: m.foundId,
                            })
                          }
                        >
                          Cet objet semble être le mien{" "}
                          <Icon name="arrow" size={17} />
                        </button>
                      </div>
                    </article>
                  );
                })}
              </div>
            </>
          )}
          {page === "claims" && (
            <section className="claims-list">
              {data.claims.map((claim) => (
                <article key={claim.id} className="panel claim-card">
                  <div className="claim-head">
                    <div>
                      <span className="eyebrow">RÉCLAMATION #{claim.id}</span>
                      <h3>
                        {declarationsById.get(claim.foundId)?.description ||
                          "Objet trouvé #" + claim.foundId}
                      </h3>
                      <p className="meta">
                        Objet perdu #{claim.lostId}
                        {manager && " · Demandeur #" + claim.demandeurId}
                      </p>
                    </div>
                    <Badge value={claim.decision} />
                  </div>
                  <div className="private-proof">
                    <span>
                      <Icon name="lock" size={16} /> Preuve confidentielle
                    </span>
                    <p>{claim.proof}</p>
                  </div>
                  {claim.motif && (
                    <p className="decision-reason">
                      <strong>Motif de la décision :</strong> {claim.motif}
                    </p>
                  )}
                  {manager && claim.decision === "EN_ATTENTE" && (
                    <button
                      className="button"
                      onClick={() => setModal({ kind: "decision", claim })}
                    >
                      Examiner et décider <Icon name="arrow" size={17} />
                    </button>
                  )}
                  {manager &&
                    claim.decision === "ACCEPTEE" &&
                    !data.returns.some((r) => r.claimId === claim.id) && (
                      <button
                        className="button"
                        onClick={() =>
                          setModal({
                            kind: "schedule",
                            claim,
                            requestKey: crypto.randomUUID(),
                          })
                        }
                      >
                        Préparer la restitution <Icon name="arrow" size={17} />
                      </button>
                    )}
                </article>
              ))}
              {!loading && !data.claims.length && (
                <Empty title="Aucune réclamation" icon="claim">
                  Une correspondance te semble juste ? Dépose une preuve depuis
                  l’onglet Correspondances.
                </Empty>
              )}
            </section>
          )}
          {page === "returns" && (
            <section className="returns-list">
              {data.returns.map((r) => (
                <article key={r.id} className="panel return-card">
                  <span
                    className={
                      "return-symbol " + (r.status === "TERMINE" ? "done" : "")
                    }
                  >
                    <Icon
                      name={r.status === "TERMINE" ? "check" : "return"}
                      size={31}
                    />
                  </span>
                  <div className="return-description">
                    <span className="eyebrow">RESTITUTION #{r.id}</span>
                    <h3>
                      {declarationsById.get(r.foundId)?.description ||
                        "Objet trouvé #" + r.foundId}
                    </h3>
                    <p className="meta">
                      <Icon name="pin" size={16} />
                      {r.pointAccueil}
                      <span>·</span>
                      <Icon name="clock" size={16} />
                      {dateLabel(r.slot, true)}
                    </p>
                    {r.dateRemise && (
                      <p className="meta">
                        Remis le {dateLabel(r.dateRemise, true)}. La clôture des
                        déclarations se propage automatiquement.
                      </p>
                    )}
                  </div>
                  <div className="return-actions">
                    <Badge value={r.status} />
                    {manager && r.status === "PLANIFIE" && (
                      <button
                        className="button"
                        onClick={() =>
                          setModal({ kind: "complete", appointment: r })
                        }
                      >
                        Confirmer la remise
                      </button>
                    )}
                  </div>
                </article>
              ))}
              {!loading && !data.returns.length && (
                <Empty title="Pas encore de rendez-vous" icon="return">
                  Après l’acceptation d’une réclamation, le gestionnaire prépare
                  la remise à l’accueil.
                </Empty>
              )}
            </section>
          )}
          <div className="content-footer">
            <Logo />
            <span>Les retrouvailles commencent par l’entraide.</span>
          </div>
        </main>
      </div>
      {modal?.kind === "declaration" && (
        <Modal
          title={
            modal.declaration ? "Modifier ma déclaration" : "Déclarer un objet"
          }
          onClose={() => setModal(null)}
        >
          <DeclarationForm
            declaration={modal.declaration}
            save={saveDeclaration}
          />
        </Modal>
      )}
      {modal?.kind === "claim" && (
        <Modal title="Reconnaître mon objet" onClose={() => setModal(null)}>
          <p>
            Objet perdu #{modal.lostId} → objet trouvé #{modal.foundId}
          </p>
          <div className="privacy-note">
            <Icon name="lock" size={19} /> Cette preuve sera visible uniquement
            par toi et le gestionnaire.
          </div>
          <Form
            submit="Envoyer ma réclamation"
            onSubmit={async (form) => {
              await act(
                () =>
                  api(auth, "/claims", {
                    method: "POST",
                    body: {
                      lostId: modal.lostId,
                      foundId: modal.foundId,
                      proof: form.get("proof"),
                    },
                  }),
                "Réclamation envoyée au gestionnaire.",
              );
              setModal(null);
              setPage("claims");
            }}
          >
            <Field
              title="Ma preuve de propriété"
              hint="Un détail spécifique : contenu, marque personnelle ou autre élément vérifiable."
            >
              <textarea name="proof" required maxLength={5000} rows={5} />
            </Field>
          </Form>
        </Modal>
      )}
      {modal?.kind === "decision" && (
        <Modal
          title={"Décider · Réclamation #" + modal.claim.id}
          onClose={() => setModal(null)}
        >
          <div className="private-proof">
            <span>
              <Icon name="lock" size={16} /> Preuve à examiner
            </span>
            <p>{modal.claim.proof}</p>
          </div>
          <Form
            submit="Enregistrer la décision"
            onSubmit={async (form) => {
              await act(
                () =>
                  api(auth, "/claims/" + modal.claim.id + "/decision", {
                    method: "PATCH",
                    body: {
                      decision: form.get("decision"),
                      motif: form.get("motif"),
                    },
                  }),
                "Décision enregistrée.",
              );
              setModal(null);
            }}
          >
            <Field title="Décision">
              <select name="decision">
                <option value="ACCEPTEE">Accepter la réclamation</option>
                <option value="REFUSEE">Refuser la réclamation</option>
              </select>
            </Field>
            <Field title="Motif de la décision">
              <textarea name="motif" required maxLength={1000} rows={4} />
            </Field>
          </Form>
        </Modal>
      )}
      {modal?.kind === "schedule" && (
        <Modal
          title="Préparer les retrouvailles"
          onClose={() => setModal(null)}
        >
          <Form
            submit="Confirmer le rendez-vous"
            onSubmit={async (form) => {
              const params = new URLSearchParams({
                claimId: modal.claim.id,
                slot: form.get("slot"),
                pointAccueil: form.get("pointAccueil"),
              });
              await act(
                () =>
                  api(auth, "/returns?" + params, {
                    method: "POST",
                    headers: { "Idempotency-Key": modal.requestKey },
                  }),
                "Rendez-vous enregistré.",
              );
              setModal(null);
              setPage("returns");
            }}
          >
            <Field title="Date et heure">
              <input name="slot" type="datetime-local" required />
            </Field>
            <Field title="Point de remise">
              <input
                name="pointAccueil"
                required
                maxLength={200}
                defaultValue="Accueil du campus"
              />
            </Field>
          </Form>
        </Modal>
      )}
      {modal?.kind === "complete" && (
        <Modal
          title="Confirmer la remise de l’objet"
          onClose={() => setModal(null)}
        >
          <p>
            Confirme uniquement après avoir remis physiquement l’objet au bon
            demandeur. Cette confirmation clôture le parcours.
          </p>
          <Form
            submit="L’objet a bien été remis"
            onSubmit={async () => {
              await act(
                () =>
                  api(auth, "/returns/" + modal.appointment.id + "/complete", {
                    method: "PATCH",
                  }),
                "Remise confirmée. Les déclarations seront clôturées automatiquement.",
              );
              setModal(null);
            }}
          >
            <label className="checkbox-field">
              <input type="checkbox" required /> J’ai vérifié le demandeur et
              remis l’objet.
            </label>
          </Form>
        </Modal>
      )}
    </div>
  );
}

function App() {
  const [auth, setAuth] = useState(null);
  const [error, setError] = useState(false);
  useEffect(() => {
    initializeAuth()
      .then(setAuth)
      .catch(() => setError(true));
  }, []);
  return auth?.authenticated ? (
    <Workspace auth={auth} />
  ) : (
    <Landing auth={auth} error={error} />
  );
}
createRoot(document.getElementById("root")).render(<App />);
