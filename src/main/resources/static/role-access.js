const reportsNav=document.querySelector('#reports-nav');
const salesHistoryNav=document.querySelector('#sales-history-nav');
const settingsNav=document.querySelector('#settings-nav');
function applyRoleNavigation(){
  const role=state.user?.role;
  if(reportsNav)reportsNav.hidden=!role||role==='CASHIER';
  if(salesHistoryNav){
    const viewKey=role==='CASHIER'?'mySales':'salesHistory';
    salesHistoryNav.hidden=!role;
    salesHistoryNav.dataset.i18n=viewKey;
    salesHistoryNav.textContent=t(viewKey);
    salesHistoryNav.classList.toggle('cashier-sales-nav',role==='CASHIER');
  }
  if(usersNav)usersNav.hidden=role!=='ADMIN';
  if(settingsNav)settingsNav.hidden=role!=='ADMIN';
}
const guardedRender=render;
render=async()=>{
  if(state.user?.role==='CASHIER'&&state.view==='reports')state.view='dashboard';
  applyRoleNavigation();
  return guardedRender();
};
const guardedSession=guard;
guard=()=>{
  const result=guardedSession();
  applyRoleNavigation();
  return result;
};
applyRoleNavigation();
