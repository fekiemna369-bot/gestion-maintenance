(() => {
  const {el,api,msg,run}=Gmao, form=document.querySelector('#filtre'), list=document.querySelector('#journal');
  async function charger() {
    const id=document.querySelector('#utilisateur').value;
    const rows=await api('api/journal'+(id?'?utilisateurId='+encodeURIComponent(id):''));
    list.replaceChildren();
    for(const r of rows) {
      const c=el('article','card');
      c.append(el('h2','',r.action.replace(/_/g,' ')),
        el('p','',r.utilisateur+' · utilisateur #'+r.utilisateurId),
        el('p','',r.date.replace('T',' ')),
        el('p','',r.demandeId==null?'Action de planification':'Demande #'+r.demandeId),
        el('p','',r.details));
      list.append(c);
    }
    if(!rows.length) list.append(el('p','etat-vide','Aucune action enregistrée.'));
  }
  form.onsubmit=e=>{e.preventDefault();run(charger);};
  form.onreset=()=>setTimeout(()=>run(charger),0);
  run(charger);
})();
