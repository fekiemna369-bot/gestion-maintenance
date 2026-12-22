(() => {
  const root=new URL('../',document.currentScript.src);
  const el=(tag,cls,text) => { const e=document.createElement(tag); if(cls)e.className=cls; if(text!=null)e.textContent=text; return e; };
  async function api(path,method='GET',data) {
    const r=await fetch(new URL(path,root),{method,headers:data?{'Content-Type':'application/json'}:{},body:data?JSON.stringify(data):undefined});
    if(!r.ok) {
      let msg='Opération indisponible ('+r.status+').';
      try { const d=await r.json(); msg=d.message || msg; } catch(_) {}
      throw new Error(msg);
    }
    return r.status===204 ? null : r.json();
  }
  const today=() => { const d=new Date(); return [d.getFullYear(),String(d.getMonth()+1).padStart(2,'0'),String(d.getDate()).padStart(2,'0')].join('-'); };
  const now=() => { const d=new Date(); return today()+'T'+String(d.getHours()).padStart(2,'0')+':'+String(d.getMinutes()).padStart(2,'0'); };
  const msg=(s='')=>{ const m=document.querySelector('#message'); if(m)m.textContent=s; };
  const button=(label,fn,secondary=true) => {
    const b=el('button','btn'+(secondary?' btn-secondaire':''),label); b.type='button';
    b.onclick=()=>run(fn); return b;
  };
  async function run(fn) { try { msg(); await fn(); } catch(e) { msg(e.message); } }
  function options(select,rows,label) {
    select.replaceChildren();
    for(const row of rows) { const o=el('option','',label(row)); o.value=row.id; select.append(o); }
  }
  window.Gmao={root,el,api,today,now,msg,button,run,options};
})();

