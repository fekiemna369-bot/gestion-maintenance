/* =====================================================================
   Gestion de maintenance — client API commun (tous les modules)
   À inclure AVANT le script de la page :
     <script src="../../js/api.js"></script>
   Expose deux objets globaux : Api (appels serveur) et Ui (petits utilitaires d'affichage).

   Conventions côté serveur (voir le guide d'équipe) :
     - toutes les routes JSON sont sous  <contexte>/api/<module>
     - GET pour lire, POST (formulaire classique) pour écrire
     - en cas d'erreur : code HTTP + {"erreur":true,"regle":"...","message":"..."}
   ===================================================================== */

(function () {
  'use strict';

  // Racine de l'application, déduite de l'adresse de ce fichier (<contexte>/js/api.js).
  // Fonctionne quel que soit le dossier de la page et le nom du contexte Tomcat.
  const RACINE = new URL('..', document.currentScript.src);

  /** Erreur renvoyée par le serveur : status HTTP, règle métier, message lisible. */
  class ApiErreur extends Error {
    constructor(status, regle, message) {
      super(message);
      this.status = status;
      this.regle = regle;
    }
  }

  function url(chemin, params) {
    const u = new URL(chemin.replace(/^\/+/, ''), RACINE);
    if (params) {
      for (const [cle, valeur] of Object.entries(params)) {
        if (valeur !== undefined && valeur !== null && valeur !== '') u.searchParams.set(cle, valeur);
      }
    }
    return u;
  }

  /** Objet JS ou <form> -> corps x-www-form-urlencoded (lu par request.getParameter côté servlet).
   *  Un tableau donne la clé répétée : {competences:[1,2]} -> competences=1&competences=2 */
  function corps(donnees) {
    if (donnees instanceof HTMLFormElement) return new URLSearchParams(new FormData(donnees));
    if (donnees instanceof FormData) return new URLSearchParams(donnees);
    const p = new URLSearchParams();
    for (const [cle, valeur] of Object.entries(donnees || {})) {
      if (valeur === undefined || valeur === null) continue;
      if (Array.isArray(valeur)) valeur.forEach(v => p.append(cle, v));
      else p.append(cle, valeur);
    }
    return p;
  }

  const MESSAGES_PAR_STATUS = {
    401: 'Vous devez être connecté.',
    403: 'Accès refusé pour votre rôle.',
    404: 'Ressource introuvable.',
    500: 'Erreur interne du serveur.'
  };

  /** Message d'une page d'erreur Tomcat (resp.sendError(409, "...")) : "<p><b>Message</b> ...</p>". */
  function messageTomcat(html) {
    const m = /<b>\s*Message\s*<\/b>\s*([\s\S]*?)<\/p>/i.exec(html || '');
    if (!m) return null;
    const texte = new DOMParser().parseFromString(m[1], 'text/html').body.textContent.trim();
    return texte || null;
  }

  async function requete(methode, chemin, { params, donnees, json: envoyerJson } = {}) {
    const headers = { 'Accept': 'application/json' };
    let body;
    if (methode !== 'GET') {
      if (envoyerJson) {
        headers['Content-Type'] = 'application/json; charset=UTF-8';
        body = JSON.stringify(donnees || {});
      } else {
        body = corps(donnees);
      }
    }

    let reponse;
    try {
      reponse = await fetch(url(chemin, params), { method: methode, body, headers, credentials: 'same-origin' });
    } catch (e) {
      throw new ApiErreur(0, 'RESEAU', 'Serveur injoignable. Vérifiez que Tomcat est démarré.');
    }

    const texte = await reponse.text();
    let json = null;
    try { json = texte ? JSON.parse(texte) : null; } catch (e) { /* réponse HTML (sendError, page Tomcat) */ }

    if (reponse.ok) return json;

    // Session expirée ou absente : retour à la page de connexion.
    // La promesse ne se termine jamais, pour que la page n'affiche pas d'erreur pendant la redirection.
    if (reponse.status === 401) {
      window.location.href = new URL('login', RACINE).href;
      return new Promise(() => {});
    }

    // 1) JSON {"erreur":true,"regle":...,"message":...} (M3)   2) page d'erreur Tomcat (M4)   3) message générique
    const message = (json && json.message) || messageTomcat(texte)
      || MESSAGES_PAR_STATUS[reponse.status] || ('Erreur ' + reponse.status + '.');
    throw new ApiErreur(reponse.status, (json && json.regle) || 'HTTP_' + reponse.status, message);
  }

  const get = (chemin, params) => requete('GET', chemin, { params });
  /** POST formulaire classique (lu par request.getParameter) : M3. */
  const post = (chemin, donnees) => requete('POST', chemin, { donnees });
  /** POST avec un corps JSON (lu en entier par le servlet) : M4. */
  const postJson = (chemin, objet) => requete('POST', chemin, { donnees: objet, json: true });

  /**
   * Appelle le back-end et affiche l'erreur proprement dans la zone de message.
   *   const liste = await Api.appeler(() => Api.techniciens.liste(), 'msg');
   *   await Api.appeler(() => Api.techniciens.ajouter(form), 'msg', 'Technicien ajouté.');
   * Retourne le résultat, ou null en cas d'erreur (le message est déjà affiché, ex. « Capacité dépassée… »).
   */
  async function appeler(action, zoneMessage, messageSucces) {
    try {
      const resultat = await action();
      if (zoneMessage) window.Ui.message(zoneMessage, 'succes', messageSucces || '');
      return resultat;
    } catch (e) {
      if (zoneMessage) window.Ui.erreur(zoneMessage, e);
      else console.error(e);
      return null;
    }
  }

  // ================================================================ routes par module
  // Chaque membre ajoute ici les fonctions de son module (une section par module).

  /* ---- M3 : techniciens  (TechnicianController, /api/techniciens/*) ---- */
  const techniciens = {
    liste:        ()          => get('api/techniciens'),
    un:           (id)        => get('api/techniciens/' + id),
    competences:  ()          => get('api/techniciens/competences'),
    candidats:    ()          => get('api/techniciens/candidats'),
    charge:       (date)      => get('api/techniciens/charge', { date }),
    disponibilite: (id, date) => get('api/techniciens/' + id + '/disponibilite', { date }),
    indisponibilites: (id, du, au) => get('api/techniciens/' + id + '/indisponibilites', { du, au }),

    /** donnees : { utilisateurId, capacite, competences: [ids] } ou un <form> */
    ajouter:      (donnees)     => post('api/techniciens', donnees),
    /** donnees : { capacite, competences: [ids] } ; pour tout décocher, ajouter competencesVides: 1 */
    modifier:     (id, donnees) => post('api/techniciens/' + id + '/modifier', donnees),
    supprimer:    (id)          => post('api/techniciens/' + id + '/supprimer'),
    /** donnees : { du, au (facultatif), motif } -> { message, joursAvecInterventions, avertissement } */
    declarerIndisponibilite: (id, donnees) => post('api/techniciens/' + id + '/indisponibilites', donnees),
    supprimerIndisponibilite: (idIndispo)  => post('api/techniciens/indisponibilites/' + idIndispo + '/supprimer')
  };

  /* ---- M2 : équipements ---- (à compléter par M2)        const equipements = { ... }; */
  /* ---- M4 : demandes / interventions ---- (à compléter par M4) */
  /* ---- M5 : optimisation ---- (à compléter par M5) */
  /* ---- M6 : planning / tableau de bord ---- (à compléter par M6) */

  window.Api = { RACINE, ApiErreur, url, get, post, postJson, appeler, techniciens };

  // ================================================================ utilitaires d'affichage

  /** Échappe le texte avant de l'insérer avec innerHTML (évite l'injection HTML). */
  function echapper(valeur) {
    return String(valeur ?? '').replace(/[&<>"']/g, c => (
      { '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
  }

  /** "2026-11-16" -> "16/11/2026" */
  function date(iso) {
    if (!iso) return '—';
    const [a, m, j] = String(iso).slice(0, 10).split('-');
    return j + '/' + m + '/' + a;
  }

  /** Date du jour au format AAAA-MM-JJ (pour <input type="date"> et les paramètres d'API). */
  function aujourdhui() {
    const d = new Date();
    return d.getFullYear() + '-' + String(d.getMonth() + 1).padStart(2, '0') + '-' + String(d.getDate()).padStart(2, '0');
  }

  /** "2026-12-18" -> "vendredi 18 décembre" (l'année seulement si ce n'est pas l'année en cours). */
  function jour(iso) {
    if (!iso) return '—';
    const [a, m, j] = String(iso).slice(0, 10).split('-').map(Number);
    const d = new Date(a, m - 1, j);
    const options = { weekday: 'long', day: 'numeric', month: 'long' };
    if (a !== new Date().getFullYear()) options.year = 'numeric';
    return d.toLocaleDateString('fr-FR', options);
  }

  /** Décale une date AAAA-MM-JJ de n jours. */
  function decalerJour(iso, n) {
    const [a, m, j] = String(iso).split('-').map(Number);
    const d = new Date(a, m - 1, j + n);
    return d.getFullYear() + '-' + String(d.getMonth() + 1).padStart(2, '0') + '-' + String(d.getDate()).padStart(2, '0');
  }

  /** 7.5 -> "7,5" */
  function nombre(n) {
    return n === null || n === undefined ? '—' : Number(n).toLocaleString('fr-FR', { maximumFractionDigits: 2 });
  }

  /** Affiche un message dans un élément .message (type : 'succes' | 'alerte' | 'erreur'). Texte vide = masquer. */
  function message(element, type, texte) {
    const el = typeof element === 'string' ? document.getElementById(element) : element;
    if (!el) return;
    el.className = 'message message-' + type;
    el.textContent = texte || '';
    el.hidden = !texte;
  }

  /** Raccourci pour un catch : Ui.erreur('zone-message', e) */
  function erreur(element, e) {
    message(element, 'erreur', e instanceof ApiErreur ? e.message : 'Erreur inattendue.');
    if (!(e instanceof ApiErreur)) console.error(e);
  }

  /** Jauge charge / capacité (HTML), utilisée par M3 et M6. */
  function jauge(charge, capacite) {
    const c = Number(charge) || 0;
    const cap = Number(capacite) || 0;
    const pct = cap > 0 ? Math.min(100, Math.round(c / cap * 100)) : 0;
    const etat = c > cap ? 'depassee' : (c === cap && cap > 0 ? 'pleine' : '');
    return '<div class="jauge ' + etat + '">'
      + '<div class="jauge-barre"><span style="width:' + pct + '%"></span></div>'
      + '<div class="jauge-texte">' + nombre(c) + ' h / ' + nombre(cap) + ' h</div></div>';
  }

  /** Marque le lien actif dans la barre de navigation : <a data-page="techniciens"> */
  function navActive(page) {
    document.querySelectorAll('.nav a[data-page]').forEach(a => {
      a.classList.toggle('actif', a.dataset.page === page);
    });
  }

  /** Pastille ronde avec les initiales, toujours de la même couleur pour la même personne. */
  function avatar(prenom, nom) {
    const initiales = ((prenom || '?')[0] + (nom || '')[0] || '').toUpperCase();
    let h = 0;
    for (const ch of (prenom || '') + (nom || '')) h = (h * 31 + ch.charCodeAt(0)) >>> 0;
    return '<span class="avatar avatar-' + (h % 5) + '" aria-hidden="true">' + echapper(initiales) + '</span>';
  }

  /** Nom de compétence lisible : 'reseau' -> 'Réseau'. */
  const NOMS_COMPETENCES = { reseau: 'Réseau', materiel: 'Matériel', logiciel: 'Logiciel', electrique: 'Électrique', mecanique: 'Mécanique' };
  function competence(nom) {
    const n = String(nom || '');
    return NOMS_COMPETENCES[n.toLowerCase()] || n.charAt(0).toUpperCase() + n.slice(1);
  }

  window.Ui = { echapper, date, jour, decalerJour, aujourdhui, nombre, message, erreur, jauge, navActive, avatar, competence };
})();
