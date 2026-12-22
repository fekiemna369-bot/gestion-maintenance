(() => {
  const {el,api,msg,button,run}=Gmao;
  const form=document.querySelector('#equipement-form'), liste=document.querySelector('#liste');
  const eid=document.querySelector('#eid'), designation=document.querySelector('#designation'), lieu=document.querySelector('#lieu');
  function reset() { eid.value=''; form.reset(); }
  async function charger() {
    const rows=await api('equipements'); liste.replaceChildren();
    for(const e of rows) {
      const c=el('article','card'); c.append(el('h2','',e.designation),el('p','',e.lieu));
      c.append(button('Modifier',()=>{eid.value=e.id;designation.value=e.designation;lieu.value=e.lieu;designation.focus();}),
        button('Supprimer',async()=>{if(confirm('Supprimer cet équipement ?')) {await api('equipements/'+e.id,'DELETE');await charger();}}));
      liste.append(c);
    }
    if(!rows.length) liste.append(el('p','etat-vide','Aucun équipement.'));
  }
  form.onsubmit=e=>{e.preventDefault();run(async()=>{
    await api('equipements'+(eid.value?'/'+eid.value:''),eid.value?'PUT':'POST',
      {designation:designation.value,lieu:lieu.value}); reset(); await charger(); msg('Équipement enregistré.');
  });};
  document.querySelector('#annuler').onclick=reset;
  run(charger);
})();

