const apiBase=new URL('../api/',document.currentScript.src);
const message=document.querySelector('#message');
const indicateurs=document.querySelector('#indicateurs');
const graphiques=document.querySelector('#graphiques');
const noms={OPEN:'Ouverte',ASSIGNED:'Assignée',IN_PROGRESS:'En cours',COMPLETED:'Terminée',CANCELLED:'Annulée',
  CRITICAL:'Critique',HIGH:'Haute',NORMAL:'Normale',LOW:'Basse',RESEAU:'Réseau',MATERIEL:'Matériel',LOGICIEL:'Logiciel',
  open:'Ouverte',assigned:'Assignée',in_progress:'En cours',completed:'Terminée',cancelled:'Annulée',
  critical:'Critique',high:'Haute',normal:'Normale',low:'Basse',reseau:'Réseau',materiel:'Matériel',logiciel:'Logiciel'};
function element(tag,cls,text) {
  const e=document.createElement(tag);
  if(cls) e.className=cls;
  if(text!=null) e.textContent=text;
  return e;
}
function carte(titre,parent,classe='') {
  const c=element('article','card '+classe);
  c.append(element('h2','',titre)); parent.append(c); return c;
}
function valeur(t,v) {
  carte(t,indicateurs).append(element('div','valeur',v??'—'));
}
function repartition(t,items) {
  const c=carte(t,graphiques,'repartition');
  const max=Math.max(1,...items.map(x=>Number(x[1])||0));
  if(!items.length) { c.append(element('p','','Aucune donnée pour le moment.')); return; }
  for(const [k,v] of items) {
    const label=noms[k]??k;
    const row=element('div','mesure'), titre=element('div','mesure-label');
    titre.append(element('span','',label),element('strong','',v));
    const bar=element('progress'); bar.max=max; bar.value=Number(v)||0;
    bar.setAttribute('aria-label',String(label));
    row.append(titre,bar); c.append(row);
  }
}
async function chargeDuJour() {
  const d=new Date();
  const date=[d.getFullYear(),String(d.getMonth()+1).padStart(2,'0'),String(d.getDate()).padStart(2,'0')].join('-');
  const r=await fetch(new URL('planning?date='+date,apiBase));
  if(!r.ok) return;
  const lignes=await r.json(), techniciens=new Map();
  for(const e of lignes) techniciens.set(e.technicienId,[e.technicien+(e.indisponible?' (indisponible)':''),e.chargeHeures]);
  repartition('Charge des techniciens aujourd’hui (h)',[...techniciens.values()]);
}
async function charger() {
  const bouton=document.querySelector('#actualiser');
  bouton.disabled=true; message.textContent='Chargement des indicateurs…';
  try {
    const r=await fetch(new URL('statistiques',apiBase));
    if(!r.ok) throw new Error(r.status===401||r.status===403?'Accès responsable requis.':'Statistiques indisponibles.');
    const d=await r.json();
    indicateurs.replaceChildren(); graphiques.replaceChildren();
    valeur('Demandes',d.total); valeur('En attente',d.enAttente);
    valeur('Délai moyen',d.delaiMoyenJours==null?'—':Number(d.delaiMoyenJours).toFixed(1)+' j');
    valeur('Respect des délais',d.respectDelaisPourcent==null?'—':Number(d.respectDelaisPourcent).toFixed(1)+' %');
    repartition('Par statut',Object.entries(d.parStatut??{}));
    repartition('Par catégorie',Object.entries(d.parCategorie??{}));
    repartition('Par priorité',Object.entries(d.parPriorite??{}));
    repartition('Équipements les plus concernés',(d.equipements??[]).slice(0,5).map(e=>[e.designation,e.nombre]));
    message.textContent='';
    try { await chargeDuJour(); } catch (_) { message.textContent='La charge du jour est momentanément indisponible.'; }
  } catch(e) { message.textContent=e.message; }
  finally { bouton.disabled=false; }
}
document.querySelector('#actualiser').onclick=charger;
charger();
