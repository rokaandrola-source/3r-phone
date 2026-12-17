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
var ins=J('installs',{}),u=J('users',{}),o=J('opens',{}),dv=J('devicever',{}),seen=J('seen',{}),t0=Date.now(),mid=new Date();mid.setHours(0,0,0,0);var m0=mid.getTime();
// Every number below counts devices (one anonymous id), never pings.
var installs=0,x;for(x in ins){installs++;}
var today=0,w7=0,id,t;
for(id in u){t=u[id]||0;if(t>=m0){today++;}if(t0-t<604800000){w7++;}}
var byVer={},onNewest=0,newest='',v1,v2,parts1,parts2,ni,ax,bx;
for(id in dv){v1=String(dv[id]||'?');byVer[v1]=(byVer[v1]||0)+1;}
for(x in byVer){if(!newest){newest=x;continue;}
parts1=String(newest).split('.');parts2=String(x).split('.');
for(ni=0;ni<3;ni++){ax=Number(parts1[ni]||0);bx=Number(parts2[ni]||0);if(bx>ax){newest=x;break;}if(bx<ax){break;}}}
onNewest=newest?(byVer[newest]||0):0;
var oi=0;for(x in o){oi+=o[x];}
var del={};for(x in seen){del[x]=0;for(var z in seen[x]){del[x]++;}}
var cc=cfg();
return out({installs:installs,activeToday:today,active7:w7,opensToday:o[day(t0)]||0,opensAll:oi,versions:byVer,newest:newest,onNewest:onNewest,behind:Math.max(0,installs-onNewest),configRev:cc.rev,configDelivered:del});}
return out({ok:true});}
function doPost(e){var b={};try{b=JSON.parse(e.postData.contents);}catch(err){}
var L=LockService.getScriptLock();try{L.waitLock(10000);}catch(err){}
try{
if(b.kind==='install'){var ins=J('installs',{}),iid=String(b.id||'');if(iid&&!ins[iid]){ins[iid]=Date.now();S('installs',ins);}return out({ok:true});}
if(b.kind==='open'){var u=J('users',{}),o=J('opens',{}),dv=J('devicever',{}),ins2=J('installs',{});var id=String(b.id||'');if(!id){return out({ok:true});}u[id]=Date.now();var d=day(Date.now());o[d]=(o[d]||0)+1;dv[id]=String(b.v||'?');if(!ins2[id]){ins2[id]=Date.now();S('installs',ins2);}S('users',u);S('opens',o);S('devicever',dv);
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
if(b.kind==='resetstats'){P().deleteProperty('installs');P().deleteProperty('users');P().deleteProperty('opens');P().deleteProperty('devicever');P().deleteProperty('versions');P().deleteProperty('seen');return out({ok:true,reset:true});}
if(b.kind==='setkey'&&b.new){var nk=String(b.new);if(nk.length<8){return out({error:'short'});}P().setProperty('ADMIN_KEY',nk);return out({ok:true});}
return out({error:'bad'});
}finally{try{L.releaseLock();}catch(err){}}}


// Editor-only helpers. doGet/doPost never call these; they run from the Apps Script editor.
/** Wipes the counters so the dashboard starts from zero after a counting fix. */
function resetStats(){P().deleteProperty('installs');P().deleteProperty('users');P().deleteProperty('opens');P().deleteProperty('devicever');P().deleteProperty('versions');P().deleteProperty('seen');Logger.log('stats reset');}
/** Logs the dashboard numbers as the admin app receives them. */
function debugStats(){Logger.log(doGet({parameter:{stats:1,key:P().getProperty('ADMIN_KEY')}}).getContent());}
