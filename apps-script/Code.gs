function P(){return PropertiesService.getScriptProperties();}
function J(k,d){try{var s=P().getProperty(k);return s?JSON.parse(s):d;}catch(e){return d;}}
function S(k,o){P().setProperty(k,JSON.stringify(o));}
function out(o){return ContentService.createTextOutput(JSON.stringify(o)).setMimeType(ContentService.MimeType.JSON);}
function day(t){var d=new Date(t);return d.getFullYear()+'-'+('0'+(d.getMonth()+1)).slice(-2)+'-'+('0'+d.getDate()).slice(-2);}
function active(){var a=J('supp',[]),r=[];for(var i=0;i<a.length;i++){if(a[i]&&a[i].active!==false){r.push({name:a[i].name,amount:a[i].amount||0});}}return r;}
function cfg(){return J('config',{rev:0,updated:0,announce:null,release:null,links:null,theme:null,features:null});}
function doGet(e){var p=(e&&e.parameter)||{};
if(p.supporters){return out({supporters:active()});}
if(p.config){var c=cfg();return out({rev:c.rev,updated:c.updated,announce:c.announce,release:c.release,links:c.links,theme:c.theme,features:c.features,supporters:active()});}
if(p.stats){var k=P().getProperty('ADMIN_KEY');if(!k||p.key!==k){return out({error:'key'});}
var ins=J('installs',{}),u=J('users',{}),o=J('opens',{}),v=J('versions',{}),seen=J('seen',{}),t0=Date.now(),ta=0,w7=0,inst=0,oi=0,del={};
for(var a1 in ins){inst++;}
for(var b1 in u){var d=u[b1];if(t0-d<86400000){ta++;}if(t0-d<604800000){w7++;}}
for(var c1 in o){oi+=o[c1];}
for(var r1 in seen){del[r1]=0;for(var z in seen[r1]){del[r1]++;}}
var cc=cfg();
return out({installs:inst,activeToday:ta,active7:w7,opensToday:o[day(t0)]||0,opensAll:oi,versions:v,configRev:cc.rev,configDelivered:del});}
return out({ok:true});}
function doPost(e){var b={};try{b=JSON.parse(e.postData.contents);}catch(err){}
var L=LockService.getScriptLock();try{L.waitLock(10000);}catch(err){}
try{
if(b.kind==='install'){var ins=J('installs',{});ins[String(b.id||'')]=Date.now();S('installs',ins);return out({ok:true});}
if(b.kind==='open'){var u=J('users',{}),o=J('opens',{}),v=J('versions',{});var id=String(b.id||'');u[id]=Date.now();var d=day(Date.now());o[d]=(o[d]||0)+1;var ver=String(b.v||'?');v[ver]=(v[ver]||0)+1;S('users',u);S('opens',o);S('versions',v);
if(b.seen!==undefined&&b.seen!==null){var sn=J('seen',{}),rv=String(b.seen);if(!sn[rv]){sn[rv]={};}sn[rv][id]=Date.now();S('seen',sn);}
return out({ok:true});}
var k=P().getProperty('ADMIN_KEY');if(!k||b.key!==k){return out({error:'key'});}
if(b.kind==='add'&&b.name){var s=J('supp',[]);s.push({name:String(b.name),amount:Number(b.amount)||0,active:true});S('supp',s);return out({ok:true});}
if(b.kind==='remove'&&b.name){var s2=J('supp',[]);for(var i=0;i<s2.length;i++){if(s2[i].name===String(b.name)){s2[i].active=false;}}S('supp',s2);return out({ok:true});}
if(b.kind==='config'){var c=cfg();
if(b.announce!==undefined){c.announce=b.announce;}
if(b.release!==undefined){c.release=b.release;}
if(b.links!==undefined){c.links=b.links;}
if(b.theme!==undefined){c.theme=b.theme;}
if(b.features!==undefined){c.features=b.features;}
c.rev=(c.rev||0)+1;c.updated=Date.now();S('config',c);return out({ok:true,rev:c.rev});}
if(b.kind==='setkey'&&b.new){var nk=String(b.new);if(nk.length<8){return out({error:'short'});}P().setProperty('ADMIN_KEY',nk);return out({ok:true});}
return out({error:'bad'});
}finally{try{L.releaseLock();}catch(err){}}}

