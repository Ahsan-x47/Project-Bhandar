const reportsNav=document.querySelector('#reports-nav');
const salesHistoryNav=document.querySelector('#sales-history-nav');
const settingsNav=document.querySelector('#settings-nav');
function applyRoleNavigation(){
  const role=state.user?.role;
  if(reportsNav)reportsNav.hidden=!role||role==='CASHIER';
  if(salesHistoryNav)salesHistoryNav.hidden=!role||role==='CASHIER';
  if(usersNav)usersNav.hidden=role!=='ADMIN';
  if(settingsNav)settingsNav.hidden=role!=='ADMIN';
}
const guardedRender=render;
render=async()=>{
  if(state.user?.role==='CASHIER'&&['reports','salesHistory'].includes(state.view))state.view='dashboard';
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
