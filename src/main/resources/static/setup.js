const setupScreen=document.querySelector('#setup');
const setupForm=document.querySelector('#setup-form');
const setupLogin=document.querySelector('#login');
const startupScreen=document.querySelector('#startup');
const startupMessage=document.querySelector('#startup-message');
const startupRetry=document.querySelector('#startup-retry');
const setupLogoInput=document.querySelector('#setup-logo');
let setupLogoData=null;

function setupReadImage(file){return new Promise((resolve,reject)=>{const reader=new FileReader();reader.onload=()=>resolve(reader.result);reader.onerror=reject;reader.readAsDataURL(file)})}
setupLogoInput?.addEventListener('change',async()=>{if(setupLogoInput.files?.[0])setupLogoData=await setupReadImage(setupLogoInput.files[0])});
document.querySelector('#setup-show-password')?.addEventListener('click',()=>{const input=document.querySelector('#setup-password');const button=document.querySelector('#setup-show-password');const visible=input.type==='text';input.type=visible?'password':'text';button.textContent=visible?'Show':'Hide';button.setAttribute('aria-pressed',String(!visible))});
setupForm?.addEventListener('submit',async event=>{
  event.preventDefault();
  const error=document.querySelector('#setup-error');
  error.textContent='';
  const values=Object.fromEntries(new FormData(setupForm));
  values.logoData=setupLogoData;
  try{
    const response=await api('/setup',{method:'POST',body:JSON.stringify(values)});
    state.setupRequired=false;
    setupScreen.classList.add('hidden');
    guard();
    showLoginForm();
    toast(response.message);
  }catch(exception){error.textContent=exception.message}
});
async function checkSetupRequired(){
  startupScreen.classList.remove('hidden');
  setupLogin.classList.add('hidden');
  setupScreen.classList.add('hidden');
  startupRetry.classList.add('hidden');
  try{
    const response=await api('/setup/status',{cache:'no-store'});
    state.setupRequired=Boolean(response.setupRequired);
    startupScreen.classList.add('hidden');
    guard();
  }catch(error){
    startupMessage.textContent=`Could not check store setup: ${error.message}`;
    startupRetry.classList.remove('hidden');
  }
}
startupRetry.addEventListener('click',checkSetupRequired);
checkSetupRequired();