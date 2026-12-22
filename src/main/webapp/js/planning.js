const dateInput=document.querySelector('#date');
const message=document.querySelector('#message');
const lignes=document.querySelector('#lignes');
const apiBase=new URL('../api/',document.currentScript.src);
function isoLocal(d) {
  return [d.getFullYear(),String(d.getMonth()+1).padStart(2,'0'),String(d.getDate()).padStart(2,'0')].join('-');
}
dateInput.value=new URLSearchParams(location.search).get('date') || isoLocal(new Date());
const statuts={open:'Ouverte',assigned:'Assignée',in_progress:'En cours',completed:'Terminée',cancelled:'Annulée'};
let requete=0;
function element(tag,classe,texte) {
  const el=document.createElement(tag);
  if (classe) el.className=classe;
  if (texte!=null) el.textContent=texte;
  return el;
}
async function charger() {
  const numero=++requete;
  lignes.replaceChildren();
  message.textContent='Chargement…';
  try {
    const res=await fetch(new URL('planning?date='+encodeURIComponent(dateInput.value),apiBase));
    if (!res.ok) throw new Error(res.status===401 || res.status===403 ? 'Accès responsable requis.' : 'Planning indisponible.');
    const data=await res.json();
    if (numero!==requete) return;
    const groupes=new Map();
    for (const e of data) {
      if (!groupes.has(e.technicienId)) groupes.set(e.technicienId,[]);
      groupes.get(e.technicienId).push(e);
    }
    for (const entries of groupes.values()) {
      const e=entries[0], li=element('li','ligne-carte'+(e.indisponible ? ' absente' : ''));
      const personne=element('div','personne');
      personne.append(element('strong','',e.technicien),element('small','',e.indisponible ? 'Indisponible' : 'Équipe technique'));
      li.append(personne);
      if (e.indisponible) li.append(element('span','point point-absent',e.motif || 'Absent'));
      else {
        const charge=element('div','charge');
        charge.append(element('div','detail',e.chargeHeures+' h prévues sur 8 h'));
        const jauge=element('progress','jauge'); jauge.max=8; jauge.value=e.chargeHeures;
        jauge.setAttribute('aria-label','Charge de '+e.technicien);
        charge.append(jauge); li.append(charge);
      }
      const taches=element('div','taches');
      for (const t of entries) {
        if (t.demandeId!=null) taches.append(element('div','',
          '#'+t.demandeId+' · '+t.equipement+' · '+t.dureeHeures+' h · '+(statuts[t.statut] || t.statut)));
      }
      if (!taches.childElementCount) taches.append(element('div','detail','Aucune intervention prévue'));
      li.append(taches); lignes.append(li);
    }
    message.textContent=data.length ? '' : 'Personne dans l’équipe pour l’instant.';
  } catch(e) { if (numero===requete) message.textContent=e.message; }
}
function deplacer(n) {
  if (!dateInput.value) return;
  const d=new Date(dateInput.value+'T12:00:00'); d.setDate(d.getDate()+n);
  dateInput.value=isoLocal(d); charger();
}
document.querySelector('#avant').onclick=()=>deplacer(-1);
document.querySelector('#apres').onclick=()=>deplacer(1);
document.querySelector('#auj').onclick=()=>{ dateInput.value=isoLocal(new Date()); charger(); };
dateInput.onchange=charger;
charger();
