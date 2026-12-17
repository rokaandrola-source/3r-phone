function P(){return PropertiesService.getScriptProperties();}
function J(k,d){try{var s=P().getProperty(k);return s?JSON.parse(s):d;}catch(e){return d;}}
function S(k,o){P().setProperty(k,JSON.stringify(o));}
function out(o){return ContentService.createTextOutput(JSON.stringify(o)).setMimeType(ContentService.MimeType.JSON);}
function day(t){var d=new Date(t);return d.getFullYear()+'-'+('0'+(d.getMonth()+1)).slice(-2)+'-'+('0'+d.getDate()).slice(-2);}
function active(){var a=J('supp',[]),r=[];for(var i=0;i<a.length;i++){if(a[i]&&a[i].active!==false){r.push({name:a[i].name,amount:a[i].amount||0});}}return r;}
/**
 * One canonical form for a phone number, so the same person typed with a country code, spaces or
 * dashes still lands on the same row: digits only, and the Egyptian local shape (01xxxxxxxxx).
 */
function phoneKey(s){var d=String(s||'').replace(/[^0-9]/g,'');
if(d.indexOf('00')===0){d=d.slice(2);}
if(d.length>10&&d.indexOf('20')===0){d=d.slice(2);}
if(d.length===10&&d.charAt(0)==='1'){d='0'+d;}
return d;}
/** Index of the supporter that already owns this number, or -1. */
function byPhone(a,p){var k=phoneKey(p);if(!k){return -1;}
for(var i=0;i<a.length;i++){if(a[i]&&a[i].phone&&phoneKey(a[i].phone)===k){return i;}}return -1;}

function cfg(){return J('config',{rev:0,updated:0,announce:null,release:null,links:null,theme:null,features:null});}
function doGet(e){var p=(e&&e.parameter)||{};
if(p.supporters){return out({supporters:active()});}
if(p.config){var c=cfg();return out({rev:c.rev,updated:c.updated,announce:c.announce,release:c.release,links:c.links,theme:c.theme,features:c.features,supporters:active()});}
if(p.feedback){var kf=P().getProperty('ADMIN_KEY');if(!kf||p.key!==kf){return out({error:'key'});}var ids=J('FB_LIST',[]),items=[];for(var fi=ids.length-1;fi>=0&&items.length<100;fi--){var rr=J('FB:'+ids[fi],null);if(rr){items.push(rr);}}return out({ok:true,items:items});}
if(p.fbpic){var kp=P().getProperty('ADMIN_KEY');if(!kp||p.key!==kp){return out({error:'key'});}try{var fb2=DriveApp.getFileById(String(p.fbpic));var bb=fb2.getBlob();return out({ok:true,mime:bb.getContentType(),data:Utilities.base64Encode(bb.getBytes())});}catch(err3){return out({error:'pic'});}}
if(p.stats){
var k=P().getProperty('ADMIN_KEY');if(!k||p.key!==k){return out({error:'key'});}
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
if(b.kind==='feedback'){var ft=String(b.text||'').trim();if(ft.length<3){return out({error:'text'});}if(ft.length>1000){ft=ft.slice(0,1000);}
var fpic='';try{if(b.pic&&b.pic.data){var f0=folder_(),by=Utilities.base64Decode(String(b.pic.data));if(by.length>8*1024*1024){return out({error:'big'});}fpic=f0.createFile(Utilities.newBlob(by,String(b.pic.mime||'image/jpeg'),'fb-'+Date.now()+'.jpg')).getId();}}catch(err){fpic='';}
var fid='fb'+Date.now()+'-'+Math.floor(Math.random()*1000);
var rec={id:fid,ts:Date.now(),type:String(b.type||'s'),text:ft,phone:phoneKey(b.phone||''),dev:String(b.id||''),pic:fpic,seen:false};
P().setProperty('FB:'+fid,JSON.stringify(rec));
var fl=J('FB_LIST',[]);fl.push(fid);if(fl.length>200){var drop=fl.splice(0,fl.length-200);for(var di=0;di<drop.length;di++){try{P().deleteProperty('FB:'+drop[di]);}catch(err2){}}}S('FB_LIST',fl);
return out({ok:true,id:fid});}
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
if(b.kind==='suplist'){var sl=J('supp',[]),ro=[];for(var q=0;q<sl.length;q++){var e0=sl[q];if(!e0){continue;}ro.push({name:e0.name,amount:e0.amount||0,phone:e0.phone||'',active:e0.active!==false});}return out({ok:true,supporters:ro});}
if(b.kind==='supfind'){var a1=J('supp',[]),i1=byPhone(a1,b.phone);
if(i1<0){return out({ok:true,found:false,phone:phoneKey(b.phone)});}
return out({ok:true,found:true,name:a1[i1].name,amount:a1[i1].amount||0,active:a1[i1].active!==false});}
if(b.kind==='supadd'){var k2=phoneKey(b.phone);if(!k2){return out({error:'phone'});}
var a2=J('supp',[]),i2=byPhone(a2,b.phone),delta=Number(b.amount)||0;
if(i2>=0){a2[i2].amount=(a2[i2].amount||0)+delta;if(b.name&&String(b.name).trim()){a2[i2].name=String(b.name).trim();}a2[i2].active=true;S('supp',a2);
return out({ok:true,created:false,name:a2[i2].name,amount:a2[i2].amount});}
var nm2=String(b.name||'').trim();if(!nm2){return out({error:'name'});}
a2.push({name:nm2,amount:delta,phone:k2,active:true});S('supp',a2);
return out({ok:true,created:true,name:nm2,amount:delta});}
if(b.kind==='suplink'){var k3=phoneKey(b.phone),nm3=String(b.name||'').trim(),a3=J('supp',[]);
if(!k3||!nm3){return out({error:'bad'});}
if(byPhone(a3,b.phone)>=0){return out({error:'taken'});}
for(var i3=0;i3<a3.length;i3++){if(a3[i3]&&a3[i3].name===nm3&&!a3[i3].phone){a3[i3].phone=k3;S('supp',a3);
return out({ok:true,name:nm3,amount:a3[i3].amount||0});}}
return out({error:'nofind'});}
if(b.kind==='supremove'){var k4=phoneKey(b.phone),a4=J('supp',[]),i4=byPhone(a4,b.phone);if(i4<0){return out({error:'nofind'});}a4[i4].active=false;S('supp',a4);return out({ok:true});}
if(b.kind==='fbdel'&&b.id0){var dk='FB:'+String(b.id0),dv3=P().getProperty(dk);if(dv3){var dro=JSON.parse(dv3);if(dro.pic){try{DriveApp.getFileById(dro.pic).setTrashed(true);}catch(err4){}}}P().deleteProperty(dk);var dl=J('FB_LIST',[]),nl=[];for(var di2=0;di2<dl.length;di2++){if(dl[di2]!==String(b.id0)){nl.push(dl[di2]);}}S('FB_LIST',nl);return out({ok:true});}
if(b.kind==='fbseen'&&b.id0){var rk='FB:'+String(b.id0),rv2=P().getProperty(rk);if(rv2){var ro=JSON.parse(rv2);ro.seen=true;P().setProperty(rk,JSON.stringify(ro));}return out({ok:true});}
if(b.kind==='setkey'&&b.new){var nk=String(b.new);if(nk.length<8){return out({error:'short'});}P().setProperty('ADMIN_KEY',nk);return out({ok:true});}
return out({error:'bad'});
}finally{try{L.releaseLock();}catch(err){}}}


// Editor-only helpers. doGet/doPost never call these; they run from the Apps Script editor.
/** Wipes the counters so the dashboard starts from zero after a counting fix. */
function resetStats(){P().deleteProperty('installs');P().deleteProperty('users');P().deleteProperty('opens');P().deleteProperty('devicever');P().deleteProperty('versions');P().deleteProperty('seen');Logger.log('stats reset');}
/** Logs the dashboard numbers as the admin app receives them. */
function debugStats(){Logger.log(doGet({parameter:{stats:1,key:P().getProperty('ADMIN_KEY')}}).getContent());}

/**
 * Editor-only: asks Google for the Drive permission the feedback pictures need, and creates the
 * folder they go into. Run it once from the editor; the web app itself never calls it.
 */
/** The Drive folder that holds the pictures people send with feedback. Created on first use. */
function folder_() {
  var p = P();
  var id = p.getProperty('FEEDBACK_FOLDER');
  var f = null;
  if (id) { try { f = DriveApp.getFolderById(id); } catch (e) { f = null; } }
  if (!f) {
    var it = DriveApp.getFoldersByName('3R Feedback');
    f = it.hasNext() ? it.next() : DriveApp.createFolder('3R Feedback');
    p.setProperty('FEEDBACK_FOLDER', f.getId());
  }
  return f;
}
function authorizeDrive() {
  var f = folder_();
  Logger.log('feedback folder: ' + f.getName() + ' (' + f.getId() + ')');
  return f.getId();
}

// Editor-only: removes the test messages left by the server checks, with their pictures.
function fbWipe() {
  var p = P(), ids = J('FB_LIST', []), gone = 0;
  for (var i = 0; i < ids.length; i++) {
    var r = J('FB:' + ids[i], null);
    if (r && r.pic) { try { DriveApp.getFileById(r.pic).setTrashed(true); } catch (e) {} }
    p.deleteProperty('FB:' + ids[i]);
    gone++;
  }
  S('FB_LIST', []);
  Logger.log('wiped ' + gone + ' feedback records');
  return gone;
}
