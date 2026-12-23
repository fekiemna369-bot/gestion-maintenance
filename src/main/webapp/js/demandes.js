(() => {
  const {el,api,today,now,msg,button,run,options}=Gmao;
  const liste=document.querySelector('#liste'), form=document.querySelector('#nouvelle');
  let role='', techs=[], equipements=[], competences=[], demandes=[];
  const statuts={OPEN:'Ouverte',ASSIGNED:'Assignée',IN_PROGRESS:'En cours',COMPLETED:'Terminée',CANCELLED:'Annulée'};
  const priorites={LOW:'Basse',NORMAL:'Normale',HIGH:'Haute',CRITICAL:'Critique'};
  const nom=(arr,id,prop)=>arr.find(x=>Number(x.id)===Number(id))?.[prop] || '#'+id;
  function field(label,type,value) {
    const wrap=el('label','champ',label), input=el('input'); input.type=type; input.value=value; input.required=true; wrap.append(input); return [wrap,input];
  }
  function actionForm(card,title,fields,submit) {
    const details=el('details'), summary=el('summary','',title), f=el('form','formulaire');
    details.append(summary,f); fields.forEach(x=>f.append(x));
    const b=el('button','btn',title); f.append(b);
    f.onsubmit=e=>{e.preventDefault();run(submit);}; card.append(details);
  }
  async function action(id,nomAction,body={}) { await api('api/demandes/'+id+'/'+nomAction,'POST',body); await charger(); }
  function carte(d) {
    const c=el('article','card demande-carte'); c.append(el('h2','','Demande #'+d.id),
      el('p','',nom(equipements,d.equipementId,'designation')+' · '+nom(competences,d.competenceId,'nom')),
      el('p','',d.description),el('span','point '+(d.statut==='OPEN'?'statut-ouvert':['ASSIGNED','IN_PROGRESS'].includes(d.statut)?'statut-actif':'statut-fini'),statuts[d.statut]||d.statut),
      el('p','detail',(priorites[d.priorite]||d.priorite)+' · '+d.dureeEstimeeHeures+' h · '+String(d.dateSignalement).slice(0,10)));
    const actions=el('div','ligne'); c.append(actions);
    if(role==='REQUESTER' && d.statut==='OPEN') {
      const ew=el('label','champ','Équipement'), es=el('select'); options(es,equipements,e=>e.designation);
      es.value=String(d.equipementId); ew.append(es);
      const cw=el('label','champ','Compétence'), cs=el('select'); options(cs,competences,c=>c.nom);
      cs.value=String(d.competenceId); cw.append(cs);
      const [dw,description]=field('Description','text',d.description);
      const [hw,hours]=field('Durée estimée (h)','number',d.dureeEstimeeHeures);
      hours.min='1'; hours.max='8'; hours.step='.01';
      const pw=el('label','champ','Priorité'), ps=el('select');
      for(const [v,n] of Object.entries(priorites)) { const o=el('option','',n); o.value=v; ps.append(o); }
      ps.value=d.priorite; pw.append(ps);
      actionForm(c,'Modifier',[ew,cw,dw,hw,pw],async()=>{
        await api('api/demandes/'+d.id,'PUT',{equipementId:Number(es.value),competenceId:Number(cs.value),
          description:description.value,dureeEstimeeHeures:Number(hours.value),priorite:ps.value});
        await charger();
      });
    }
    if(role==='MAINTENANCE_MANAGER' && d.statut==='OPEN') {
      const wrap=el('label','champ','Technicien'), select=el('select'); options(select,techs,t=>t.prenom+' '+t.nom); wrap.append(select);
      const [date,day]=field('Date prévue','date',today());
      actionForm(c,'Affecter',[wrap,date],()=>action(d.id,'assigner',{technicienId:Number(select.value),date:day.value}));
      const pw=el('label','champ','Priorité'), ps=el('select');
      for(const [v,n] of Object.entries(priorites)) { const o=el('option','',n); o.value=v; ps.append(o); }
      ps.value=d.priorite; pw.append(ps);
      actionForm(c,'Modifier la priorité',[pw],async()=>{await api('api/demandes/'+d.id,'PUT',{priorite:ps.value});await charger();});
    }
    if(role==='TECHNICIAN' && d.statut==='ASSIGNED') {
      const [startWrap,start]=field('Début de l’intervention','datetime-local',now());
      actionForm(c,'Démarrer',[startWrap],()=>action(d.id,'demarrer',{dateDebut:start.value}));
    }
    if(role==='TECHNICIAN' && d.statut==='IN_PROGRESS') {
      const [cw,cause]=field('Cause de la panne','text',''), [aw,act]=field('Action réalisée','text','');
      const [dw,duree]=field('Durée réelle (h)','number','1'); duree.min='.01'; duree.step='.01';
      const [fw,fin]=field('Date de fin','datetime-local',now());
      actionForm(c,'Terminer',[cw,aw,dw,fw],()=>action(d.id,'terminer',{causePanne:cause.value,
        actionRealisee:act.value,dureeReelleHeures:Number(duree.value),dateFin:fin.value}));
    }
    if((role==='MAINTENANCE_MANAGER' && !['COMPLETED','CANCELLED'].includes(d.statut)) ||
      (role==='REQUESTER' && ['OPEN','ASSIGNED'].includes(d.statut)))
      actions.append(button('Annuler',()=>action(d.id,'annuler')));
    return c;
  }
  const recherche=document.querySelector('#recherche-demandes');
  const statut=document.querySelector('#statut-demandes');
  const compte=document.querySelector('#compte-demandes');
  const normaliser=s=>String(s??'').toLocaleLowerCase('fr').normalize('NFD').replace(/[\u0300-\u036f]/g,'');
  function afficher() {
    const terme=normaliser(recherche.value.trim());
    const visibles=demandes.filter(d=>(!statut.value || d.statut===statut.value) &&
      normaliser([d.id,d.description,nom(equipements,d.equipementId,'designation'),nom(competences,d.competenceId,'nom'),statuts[d.statut]].join(' ')).includes(terme));
    liste.replaceChildren(...visibles.map(carte));
    compte.textContent=visibles.length+' sur '+demandes.length+' demande'+(demandes.length===1?'':'s');
    if(!visibles.length) liste.append(el('p','etat-vide',demandes.length?'Aucune demande ne correspond aux filtres.':'Aucune demande.'));
  }
  recherche.addEventListener('input',afficher);
  statut.addEventListener('change',afficher);
  async function charger() {
    demandes=await api('api/demandes'); afficher();
  }
  async function init() {
    const ctx=await api('api/contexte'); role=ctx.role;
    document.querySelectorAll('.manager-nav').forEach(a=>a.hidden=role!=='MAINTENANCE_MANAGER');
    [equipements,competences]=await Promise.all([api('api/demandes/equipements'),api('api/techniciens/competences')]);
    if(role==='MAINTENANCE_MANAGER') techs=await api('api/techniciens');
    options(document.querySelector('#equipement'),equipements,e=>e.designation+' · '+e.lieu);
    options(document.querySelector('#competence'),competences,c=>c.nom);
    document.querySelector('#creation').hidden=role!=='REQUESTER';
    document.querySelector('#signalement').value=now();
    await charger();
  }
  form.onsubmit=e=>{e.preventDefault();run(async()=>{
    const d=Object.fromEntries(new FormData(form));
    d.equipementId=Number(d.equipementId); d.competenceId=Number(d.competenceId);
    d.dureeEstimeeHeures=Number(d.dureeEstimeeHeures);
    await api('api/demandes','POST',d); form.reset(); document.querySelector('#signalement').value=now(); await charger(); msg('Demande créée.');
  });};
  run(init);
})();

