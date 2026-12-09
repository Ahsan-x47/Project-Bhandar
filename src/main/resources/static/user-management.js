const usersNav=document.querySelector('#users-nav');
const requestAccess=document.querySelector('#request-access');
const loginForm=document.querySelector('#login-form');

function userLanguage(){return document.documentElement.lang==='bn'?'bn':'en'}
function userText(en,bn){return userLanguage()==='bn'?bn:en}
function updateUserLabels(){
  if(requestAccess)requestAccess.textContent=userText('Request access','অ্যাক্সেসের জন্য আবেদন করুন');
  if(usersNav)usersNav.textContent=userText('Users','ব্যবহারকারী');
}
function userFormMarkup(){
  return `<div class="brand-mark">ভা</div><p class="eyebrow">BHANDAR</p><h1>${userText('Request access','অ্যাক্সেসের জন্য আবেদন')}</h1><p class="muted">${userText('An administrator must approve your account before you can sign in.','প্রবেশের আগে একজন প্রশাসক আপনার অ্যাকাউন্ট অনুমোদন করবেন।')}</p><label>${userText('Display name','নাম')}<input name="displayName" required></label><label>${userText('Username','ব্যবহারকারীর নাম')}<input name="username" required></label><label>${userText('Password','পাসওয়ার্ড')}<span class="password-field"><input id="request-password" name="password" type="password" required><button id="request-show-password" class="password-toggle" type="button">${userText('Show','দেখুন')}</button></span></label><label>${userText('Requested role','প্রস্তাবিত ভূমিকা')}<select name="requestedRole"><option value="CASHIER">${userText('Cashier','ক্যাশিয়ার')}</option><option value="MANAGER">${userText('Manager','ম্যানেজার')}</option></select></label><p id="login-error" class="error"></p><button class="button primary" type="submit">${userText('Submit request','আবেদন পাঠান')}</button><button id="back-to-login" class="text-button" type="button">${userText('Back to sign in','প্রবেশে ফিরে যান')}</button><a class="text-button" href="/user-manual.pdf" target="_blank" rel="noopener">${userText('User manual','ব্যবহারকারী নির্দেশিকা')}</a>`;
}
function wirePasswordToggle(inputId='login-password',buttonId='show-password'){
  const input=document.querySelector(`#${inputId}`);
  const button=document.querySelector(`#${buttonId}`);
  if(!input||!button)return;
  button.onclick=()=>{
    const visible=input.type==='text';
    input.type=visible?'password':'text';
    button.textContent=visible?(userLanguage()==='bn'?'দেখুন':'Show'):(userLanguage()==='bn'?'লুকান':'Hide');
    button.setAttribute('aria-pressed',String(!visible));
  };
}
function showLoginForm(){
  loginForm.innerHTML='<div class="brand-mark">ভা</div><p class="eyebrow">BHANDAR</p><h1 data-i18n="signIn">Sign in to your store</h1><p class="muted" data-i18n="signInHint">Inventory, sales and reports in one place.</p><label><span data-i18n="username">Username</span><input name="username" required autocomplete="username"></label><label><span data-i18n="password">Password</span><span class="password-field"><input id="login-password" name="password" type="password" required autocomplete="current-password"><button id="show-password" class="password-toggle" type="button">Show</button></span></label><p id="login-error" class="error"></p><button class="button primary" type="submit" data-i18n="signIn">Sign in</button><button id="request-access" class="text-button" type="button">Request access</button><a class="text-button" href="/user-manual.pdf" target="_blank" rel="noopener" data-i18n="userManual">User manual</a><button id="login-language" class="text-button" type="button">বাংলা</button>';
  loginForm.onsubmit=login;
  wirePasswordToggle();
  document.querySelector('#request-access').onclick=showRequestForm;
  document.querySelector('#login-language').onclick=()=>setLanguage(state.lang==='en'?'bn':'en');
}
window.clearLoginForm=()=>{
  if(!loginForm)return;
  loginForm.reset();
  const password=document.querySelector('#login-password');
  const error=document.querySelector('#login-error');
  if(password){password.type='password';password.value='';}
  if(error){error.textContent='';error.style.color='';}
  const toggle=document.querySelector('#show-password');
  if(toggle){toggle.textContent=userLanguage()==='bn'?'দেখুন':'Show';toggle.setAttribute('aria-pressed','false');}
};
function showRequestForm(){
  loginForm.innerHTML=userFormMarkup();
  wirePasswordToggle('request-password','request-show-password');
  loginForm.onsubmit=async event=>{
    event.preventDefault();
    const error=document.querySelector('#login-error');
    try{
      const response=await api('/auth/register',{method:'POST',body:JSON.stringify(Object.fromEntries(new FormData(loginForm)))});
      error.textContent=response.message;
      error.style.color='var(--blue)';
      setTimeout(showLoginForm,1800);
    }catch(errorResponse){error.textContent=errorResponse.message}
  };
  document.querySelector('#back-to-login').onclick=showLoginForm;
}
async function usersView(){
  const users=await api('/users');
  layout(userText('Users and approvals','ব্যবহারকারী ও অনুমোদন'),`<section class="card"><div class="section-title"><h3>${userText('Account requests and access','অ্যাকাউন্ট আবেদন ও অ্যাক্সেস')}</h3></div><div class="table-wrap"><table><tr><th>${userText('Name','নাম')}</th><th>${userText('Username','ব্যবহারকারীর নাম')}</th><th>${userText('Requested role','প্রস্তাবিত ভূমিকা')}</th><th>${userText('Status','অবস্থা')}</th><th>${userText('Actions','কার্যক্রম')}</th></tr>${users.map(user=>userRow(user)).join('')}</table></div></section>`);
  document.querySelectorAll('[data-approve]').forEach(button=>button.onclick=()=>approveUser(button.dataset.approve));
  document.querySelectorAll('[data-reject]').forEach(button=>button.onclick=()=>rejectUser(button.dataset.reject));
  document.querySelectorAll('[data-disable]').forEach(button=>button.onclick=()=>disableUser(button.dataset.disable));
  document.querySelectorAll('[data-enable]').forEach(button=>button.onclick=()=>enableUser(button.dataset.enable));
  document.querySelectorAll('[data-remove]').forEach(button=>button.onclick=()=>removeUser(button.dataset.remove));
  document.querySelectorAll('[data-role]').forEach(select=>select.onchange=()=>changeRole(select.dataset.role,select.value));
}
function userRow(user){
  const role=user.requestedRole||user.role;
  let actions='';
  const removeAction=user.role!=='ADMIN'?`<button class="button danger" data-remove="${user.id}">${userText('Remove permanently','স্থায়ীভাবে মুছুন')}</button>`:'';
  if(user.accountStatus==='PENDING')actions=`<button class="button primary" data-approve="${user.id}">${userText('Approve','অনুমোদন')}</button><button class="button secondary" data-reject="${user.id}">${userText('Reject','বাতিল')}</button>${removeAction}`;
  else if(user.role!=='ADMIN'&&user.accountStatus==='ACTIVE')actions=`<select data-role="${user.id}"><option value="MANAGER" ${user.role==='MANAGER'?'selected':''}>${userText('Manager','ম্যানেজার')}</option><option value="CASHIER" ${user.role==='CASHIER'?'selected':''}>${userText('Cashier','ক্যাশিয়ার')}</option></select><button class="button secondary" data-disable="${user.id}">${userText('Disable','নিষ্ক্রিয়')}</button>${removeAction}`;
  else if(user.role!=='ADMIN'&&user.accountStatus==='DISABLED')actions=`<button class="button primary" data-enable="${user.id}">${userText('Enable','সক্রিয় করুন')}</button>${removeAction}`;
  else actions=removeAction;
  return `<tr><td>${esc(user.displayName)}</td><td>${esc(user.username)}</td><td>${role||'ADMIN'}</td><td>${user.accountStatus}</td><td class="actions">${actions}</td></tr>`;
}
async function approveUser(id){const role=await sitePrompt(userText('Enter MANAGER or CASHIER','MANAGER অথবা CASHIER লিখুন'),'CASHIER');if(!role||!['MANAGER','CASHIER'].includes(role.toUpperCase()))return;try{await api(`/users/${id}/approve`,{method:'POST',body:JSON.stringify({role:role.toUpperCase()})});toast(userText('Account approved','অ্যাকাউন্ট অনুমোদিত'));usersView()}catch(error){toast(error.message)}}
async function rejectUser(id){if(!await siteConfirm(userText('Reject this account request?','এই অ্যাকাউন্ট আবেদন বাতিল করবেন?')))return;try{await api(`/users/${id}/reject`,{method:'POST'});usersView()}catch(error){toast(error.message)}}
async function disableUser(id){if(!await siteConfirm(userText('Disable this account?','এই অ্যাকাউন্ট নিষ্ক্রিয় করবেন?')))return;try{await api(`/users/${id}/disable`,{method:'POST'});usersView()}catch(error){toast(error.message)}}
async function enableUser(id){if(!await siteConfirm(userText('Enable this account?','এই অ্যাকাউন্ট সক্রিয় করবেন?')))return;try{await api(`/users/${id}/enable`,{method:'POST'});toast(userText('Account enabled','অ্যাকাউন্ট সক্রিয় হয়েছে'));usersView()}catch(error){toast(error.message)}}
async function removeUser(id){if(!await siteConfirm(userText('Permanently remove this account? This cannot be undone.','এই অ্যাকাউন্ট স্থায়ীভাবে মুছে ফেলবেন? এটি আর ফেরানো যাবে না।')))return;try{await api(`/users/${id}`,{method:'DELETE'});toast(userText('Account permanently removed','অ্যাকাউন্ট স্থায়ীভাবে মুছে ফেলা হয়েছে'));usersView()}catch(error){toast(error.message)}}
async function changeRole(id,role){try{await api(`/users/${id}/role`,{method:'PUT',body:JSON.stringify({role})});toast(userText('Role updated','ভূমিকা আপডেট হয়েছে'))}catch(error){toast(error.message)}}
if(usersNav){
  document.addEventListener('click',event=>{const target=event.target.closest('[data-view="users"]');if(!target)return;event.stopImmediatePropagation();state.view='users';usersView()},true);
  const originalRender=render;
  render=async()=>state.view==='users'?usersView():originalRender();
}
if(requestAccess)requestAccess.onclick=showRequestForm;
document.querySelectorAll('#language,#login-language').forEach(button=>button.addEventListener('click',()=>setTimeout(updateUserLabels,0)));
const originalGuard=guard;
guard=()=>{const result=originalGuard();if(usersNav)usersNav.hidden=!state.user||state.user.role!=='ADMIN';updateUserLabels();return result};
updateUserLabels();