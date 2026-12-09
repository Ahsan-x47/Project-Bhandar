state.store={storeName:'Bhandar',logoData:null};
const storeSettingsNav=document.querySelector('#settings-nav');
async function loadStoreSettings(){
  try{state.store=await api('/settings/store')}catch{}
  applyStoreBranding();
}
function applyStoreBranding(){
  const name=document.querySelector('#store-name');
  const mark=document.querySelector('#store-logo-mark');
  const logo=document.querySelector('#store-logo');
  if(name)name.textContent=state.store.storeName||'Bhandar';
  if(logo&&mark){
    if(state.store.logoData){logo.src=state.store.logoData;logo.classList.remove('hidden');mark.classList.add('hidden');}
    else{logo.removeAttribute('src');logo.classList.add('hidden');mark.classList.remove('hidden');}
  }
}
function storeName(){return state.store?.storeName||'Bhandar'}
function storeLogoMarkup(){return state.store?.logoData?`<img src="${esc(state.store.logoData)}" alt="${esc(storeName())}" style="max-width:90px;max-height:70px;object-fit:contain">`:''}
async function settingsView(){
  await loadStoreSettings();
  layout(userLanguage()==='bn'?'স্টোর সেটিংস':'Store settings',`<section class="card" style="max-width:640px"><div class="section-title"><h3>${userLanguage()==='bn'?'স্টোর পরিচয়':'Store identity'}</h3></div><form id="store-settings-form" class="form-grid"><label class="field">${userLanguage()==='bn'?'স্টোরের নাম':'Store name'}<input name="storeName" maxlength="160" required value="${esc(state.store.storeName||'Bhandar')}"></label><label class="field">${userLanguage()==='bn'?'লোগো':'Logo'}<input id="store-logo-file" type="file" accept="image/png,image/jpeg,image/webp"><small>${userLanguage()==='bn'?'ঐচ্ছিক ছবি':'Optional PNG, JPG, or WebP image'}</small></label><div class="wide" id="store-logo-preview">${storeLogoMarkup()}</div><div class="actions wide"><button class="button primary" type="submit">${userLanguage()==='bn'?'সংরক্ষণ':'Save settings'}</button></div><p id="store-settings-error" class="error wide"></p></form></section>`);
  const form=document.querySelector('#store-settings-form');
  const file=document.querySelector('#store-logo-file');
  document.querySelector('#content').insertAdjacentHTML('beforeend',`<section class="card" style="max-width:640px;margin-top:12px;border-color:#e8b6b0"><div class="section-title"><h3 style="color:#b3261e">${userLanguage()==='bn'?'ঝুঁকিপূর্ণ এলাকা':'Danger zone'}</h3></div><p class="muted">${userLanguage()==='bn'?'স্টোরের সব ডেটা স্থায়ীভাবে মুছে ফেলুন।':'Permanently remove this store and all of its data.'}</p><button id="danger-delete-store" class="button secondary" style="color:#b3261e;border-color:#e8b6b0" type="button">${userLanguage()==='bn'?'স্টোরের সব ডেটা মুছুন':'Delete all store data'}</button></section>`);
  document.querySelector('#danger-delete-store').onclick=openDangerZone;
  file.onchange=()=>{const image=file.files?.[0];if(!image)return;const reader=new FileReader();reader.onload=()=>document.querySelector('#store-logo-preview').innerHTML=`<img src="${esc(reader.result)}" alt="" style="max-width:90px;max-height:70px;object-fit:contain">`;reader.readAsDataURL(image)};
  form.onsubmit=async event=>{event.preventDefault();const error=document.querySelector('#store-settings-error');try{let logoData=state.store.logoData||null;const image=file.files?.[0];if(image)logoData=await readImage(image);state.store=await api('/settings/store',{method:'PUT',body:JSON.stringify({storeName:new FormData(form).get('storeName'),logoData})});applyStoreBranding();toast(userLanguage()==='bn'?'স্টোর সেটিংস সংরক্ষিত':'Store settings saved')}catch(exception){error.textContent=exception.message}};
}
async function openDangerZone(){
  const wrapper=siteDialogShell(`<h2>${userLanguage()==='bn'?'স্টোর ডেটা মুছে ফেলুন':'Delete store data'}</h2><p class="muted">${userLanguage()==='bn'?'এই কাজটি স্থায়ী এবং ফেরানো যাবে না।':'This action is permanent and cannot be undone.'}</p><label class="field">${userLanguage()==='bn'?'অ্যাডমিন পাসওয়ার্ড':'Administrator password'}<input id="danger-password" type="password" required></label><label class="field">${userLanguage()==='bn'?'স্টোরের নাম লিখুন':'Type the store name'}<input id="danger-store-name" value="${esc(storeName())}" required></label><label class="field">Type DELETE STORE<input id="danger-phrase" placeholder="DELETE STORE" required></label><p id="danger-error" class="error"></p><div class="actions"><button id="danger-cancel" class="button secondary" type="button">${t('cancel')}</button><button id="danger-verify" class="button primary" type="button">${userLanguage()==='bn'?'পরবর্তী':'Continue'}</button></div>`);
  wrapper.querySelector('#danger-cancel').onclick=()=>wrapper.remove();
  wrapper.querySelector('#danger-verify').onclick=async()=>{
    const request=dangerRequest(false);
    try{await api('/admin/danger/verify',{method:'POST',body:JSON.stringify(request)});showDangerBackup(wrapper,request)}catch(error){wrapper.querySelector('#danger-error').textContent=error.message}
  };
}
function dangerRequest(backupConfirmed){return{password:document.querySelector('#danger-password').value,storeName:document.querySelector('#danger-store-name').value,confirmation:document.querySelector('#danger-phrase').value,backupConfirmed}}
function showDangerBackup(wrapper,request){
  wrapper.innerHTML=`<h2>${userLanguage()==='bn'?'ব্যাকআপ তৈরি করুন':'Create backup'}</h2><p class="muted">${userLanguage()==='bn'?'চূড়ান্ত মুছে ফেলার আগে PDF স্ট্যাটাস রিপোর্ট ডাউনলোড করুন।':'Download the final PDF status snapshot before deletion.'}</p><button id="danger-download" class="button secondary" type="button">${userLanguage()==='bn'?'PDF ডাউনলোড':'Download PDF snapshot'}</button><p id="danger-backup-status" class="muted"></p><p id="danger-error" class="error"></p><div class="actions"><button id="danger-cancel" class="button secondary" type="button">${t('cancel')}</button><button id="danger-final" class="button primary" type="button" disabled>${userLanguage()==='bn'?'স্থায়ীভাবে মুছুন':'Permanently delete'}</button></div>`;
  let downloaded=false;
  wrapper.querySelector('#danger-cancel').onclick=()=>wrapper.remove();
  wrapper.querySelector('#danger-download').onclick=async()=>{try{const response=await fetch('/api/admin/danger/backup.pdf',{credentials:'same-origin'});if(!response.ok)throw Error('Could not create the PDF snapshot');const blob=await response.blob();const link=document.createElement('a');link.href=URL.createObjectURL(blob);link.download='bhandar-final-snapshot.pdf';link.click();URL.revokeObjectURL(link.href);downloaded=true;wrapper.querySelector('#danger-backup-status').textContent=userLanguage()==='bn'?'ডাউনলোড সম্পন্ন হয়েছে।':'Download complete.';wrapper.querySelector('#danger-final').disabled=false}catch(error){wrapper.querySelector('#danger-error').textContent=error.message}};
  wrapper.querySelector('#danger-final').onclick=async()=>{if(!downloaded)return;try{await api('/admin/danger/delete',{method:'POST',body:JSON.stringify({...request,backupConfirmed:true})});wrapper.remove();window.location.reload()}catch(error){wrapper.querySelector('#danger-error').textContent=error.message}};
}
function readImage(file){return new Promise((resolve,reject)=>{const reader=new FileReader();reader.onload=()=>resolve(reader.result);reader.onerror=reject;reader.readAsDataURL(file)})}
if(storeSettingsNav){
  storeSettingsNav.onclick=()=>{state.view='settings';render()};
  const previousRender=render;
  render=async()=>{await loadStoreSettings();return state.view==='settings'?settingsView():previousRender()};
}
const previousGuard=guard;
guard=()=>{const result=previousGuard();if(storeSettingsNav)storeSettingsNav.hidden=!state.user||state.user.role!=='ADMIN';return result};
