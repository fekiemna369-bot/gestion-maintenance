const apiBase=new URL('../api/',document.currentScript.src);
const message=document.querySelector('#message');
const indicateurs=document.querySelector('#indicateurs');
const graphiques=document.querySelector('#graphiques');
const noms={open:'Ouverte',assigned:'Assignée',in_progress:'En cours',completed:'Terminée',cancelled:'Annulée',
  critical:'Critique',high:'Haute',normal:'Normale',low:'Basse',reseau:'Réseau',materiel:'Matériel',logiciel:'Logiciel'};
function carte(titre, parent) {
  const c=document.createElement('article'); c.className='card';
  const h=document.createElement('h2'); h.textContent=titre; c.append(h); parent.append(c); return c;
}
function valeur(t,v) {
  const c=carte(t,indicateurs), p=document.createElement('div');
  p.className='valeur'; p.textContent=v; c.append(p);
}
function repartition(t,items) {
  const c=carte(t,graphiques);
  const max=Math.max(1,...items.map(x=>x[1]));
  if (!items.length) { c.append('Aucune donnée'); return; }
  for (const [k,v] of items) {
    const p=document.createElement('p'); p.textContent=(noms[k]??k)+' : '+v;
    const bar=document.createElement('progress'); bar.max=max; bar.value=v; p.append(bar); c.append(p);
  }
}
async function charger() {
  message.textContent='Chargement…';
  try {
    const r=await fetch(new URL('statistiques',apiBase));
    if (!r.ok) throw new Error(r.status===401 || r.status===403 ? 'Accès responsable requis.' : 'Statistiques indisponibles.');
    const d=await r.json(); indicateurs.replaceChildren(); graphiques.replaceChildren();
    valeur('Demandes',d.total); valeur('En attente',d.enAttente);
    valeur('Délai moyen',d.delaiMoyenJours==null ? '—' : d.delaiMoyenJours.toFixed(1)+' j');
    valeur('Respect des délais',d.respectDelaisPourcent==null ? '—' : d.respectDelaisPourcent.toFixed(1)+' %');
    repartition('Par statut',Object.entries(d.parStatut));
    repartition('Par catégorie',Object.entries(d.parCategorie));
    repartition('Par priorité',Object.entries(d.parPriorite));
    repartition('Équipements les plus concernés',d.equipements.slice(0,5).map(e=>[e.designation,e.nombre]));
    await chargeDuJour();
    message.textContent='';
  } catch(e) { message.textContent=e.message; }
}
document.querySelector('#actualiser').onclick=charger;
charger();

async function chargeDuJour() {
  const d=new Date();
  const date=[d.getFullYear(),String(d.getMonth()+1).padStart(2,'0'),String(d.getDate()).padStart(2,'0')].join('-');
  const r=await fetch(new URL('planning?date='+date,apiBase));
  if (!r.ok) return;
  const lignes=await r.json(), techniciens=new Map();
  for (const e of lignes) techniciens.set(e.technicienId,[e.technicien+(e.indisponible ? ' (indisponible)' : ''),e.chargeHeures]);
  repartition('Charge des techniciens aujourd’hui (h)',[...techniciens.values()]);
}
