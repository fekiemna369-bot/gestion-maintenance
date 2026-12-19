const dateInput = document.querySelector('#date');
const message = document.querySelector('#message');
const lignes = document.querySelector('#lignes');
function isoLocal(d) {
  return [d.getFullYear(),String(d.getMonth()+1).padStart(2,'0'),String(d.getDate()).padStart(2,'0')].join('-');
}
dateInput.value = isoLocal(new Date());
let requete = 0;
async function charger() {
  const numero = ++requete;
  lignes.replaceChildren();
  message.textContent = 'Chargement…';
  try {
    const res = await fetch('api/planning?date='+encodeURIComponent(dateInput.value));
    if (!res.ok) throw new Error(res.status === 401 || res.status === 403 ? 'Accès responsable requis.' : 'Planning indisponible.');
    const data = await res.json();
    if (numero !== requete) return;
    for (const e of data) {
      const tr = document.createElement('tr');
      const valeurs = [e.technicien,e.chargeHeures+' / 8 h',e.indisponible ? 'Indisponible : '+e.motif : 'Disponible',
        e.demandeId == null ? '—' : '#'+e.demandeId,e.equipement ?? '—',
        e.dureeHeures == null ? '—' : e.dureeHeures+' h',e.statut ?? '—'];
      for (const v of valeurs) { const td=document.createElement('td'); td.textContent=v; tr.append(td); }
      lignes.append(tr);
    }
    message.textContent = data.length ? '' : 'Aucun technicien.';
  } catch (e) { if (numero === requete) message.textContent=e.message; }
}
function deplacer(n) {
  if (!dateInput.value) return;
  const d = new Date(dateInput.value+'T12:00:00');
  d.setDate(d.getDate()+n); dateInput.value=isoLocal(d); charger();
}
document.querySelector('#avant').onclick=()=>deplacer(-1);
document.querySelector('#apres').onclick=()=>deplacer(1);
dateInput.onchange=charger;
charger();

