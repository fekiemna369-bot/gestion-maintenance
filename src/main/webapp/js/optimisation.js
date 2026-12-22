(() => {
  const {el,api,today,msg,button,run,options}=Gmao;
  const jour=document.querySelector('#jour'), comparaison=document.querySelector('#comparaison'), brouillons=document.querySelector('#brouillons');
  let techs=[];
  jour.value=today();
  function carte(t) { const c=el('article','card'); c.append(el('h2','',t)); return c; }
  async function post(path,data={}) { return api('api/optimisation/'+path,'POST',data); }
  function resultat(t,r,method,date) {
    const c=carte(t);
    c.append(el('div','valeur',r.scoreTotal),el('p','',r.demandesCritiquesRestantes+' demande(s) critique(s) restante(s)'));
    for(const a of r.affectations) c.append(el('p','','#'+a.demandeId+' → '+a.prenomTechnicien+' · '+a.dureeHeures+' h'));
    c.append(button('Enregistrer le brouillon',async()=>{
      await post('proposer',{date,methode:method}); await chargerBrouillons(); msg('Brouillon enregistré.');
    },false)); return c;
  }
  async function comparer() {
    const date=jour.value, d=await api('api/optimisation/comparer?date='+date);
    comparaison.replaceChildren(resultat('Glouton',d.glouton,'GREEDY',date),resultat('FIFO',d.fifo,'FIFO',date));
  }
  async function chargerBrouillons() {
    const plans=await api('api/optimisation/brouillons'); brouillons.replaceChildren();
    for(const p of plans) {
      const c=carte('Planning #'+p.id+' · '+p.date); c.append(el('p','','Score '+p.score));
      for(const l of p.lignes) {
        const row=el('div','ligne'); row.append(el('span','','#'+l.demandeId+' · '+l.technicien));
        const sel=el('select'); options(sel,techs,t=>t.prenom+' '+t.nom); sel.value=l.technicienId;
        row.append(sel,button('Modifier',async()=>{
          await post(p.id+'/modifier',{demandeId:l.demandeId,technicienId:Number(sel.value)}); await chargerBrouillons();
        })); c.append(row);
      }
      c.append(button('Valider le planning',async()=>{ await post(p.id+'/valider'); await chargerBrouillons(); comparaison.replaceChildren(); msg('Planning validé.'); },false));
      brouillons.append(c);
    }
    if(!plans.length) brouillons.append(el('p','etat-vide','Aucun brouillon.'));
  }
  document.querySelector('#calcul').onsubmit=e=>{e.preventDefault();run(comparer);};
  run(async()=>{ techs=await api('api/techniciens'); await chargerBrouillons(); });
})();

