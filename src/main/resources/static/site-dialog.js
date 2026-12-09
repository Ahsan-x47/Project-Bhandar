function siteDialogShell(content){
  const existing=document.querySelector('#site-dialog');
  if(existing)existing.remove();
  const wrapper=document.createElement('div');
  wrapper.id='site-dialog';
  wrapper.className='auth-shell';
  wrapper.innerHTML=`<div class="auth-card">${content}</div>`;
  document.body.appendChild(wrapper);
  return wrapper;
}
window.sitePrompt=function(message,initial=''){
  return new Promise(resolve=>{
    const wrapper=siteDialogShell(`<h2>${message}</h2><input id="site-dialog-value" value="${esc(initial)}" autofocus><div class="actions"><button id="site-dialog-cancel" class="button secondary" type="button">${t('cancel')}</button><button id="site-dialog-ok" class="button primary" type="button">OK</button></div>`);
    const finish=value=>{wrapper.remove();resolve(value)};
    wrapper.querySelector('#site-dialog-cancel').onclick=()=>finish(null);
    wrapper.querySelector('#site-dialog-ok').onclick=()=>finish(wrapper.querySelector('#site-dialog-value').value.trim());
    wrapper.querySelector('#site-dialog-value').onkeydown=event=>{if(event.key==='Enter')wrapper.querySelector('#site-dialog-ok').click();if(event.key==='Escape')wrapper.querySelector('#site-dialog-cancel').click()};
  });
};
window.siteConfirm=function(message){
  return new Promise(resolve=>{
    const wrapper=siteDialogShell(`<h2>${message}</h2><div class="actions"><button id="site-dialog-cancel" class="button secondary" type="button">${t('cancel')}</button><button id="site-dialog-ok" class="button primary" type="button">OK</button></div>`);
    const finish=value=>{wrapper.remove();resolve(value)};
    wrapper.querySelector('#site-dialog-cancel').onclick=()=>finish(false);
    wrapper.querySelector('#site-dialog-ok').onclick=()=>finish(true);
  });
};
