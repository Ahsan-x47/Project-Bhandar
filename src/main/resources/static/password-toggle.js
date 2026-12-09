const passwordInput=document.querySelector('#login-password');
const passwordButton=document.querySelector('#show-password');
const passwordLabels={en:{show:'Show',hide:'Hide'},bn:{show:'দেখুন',hide:'লুকান'}};
function updatePasswordLabel(){
  if(!passwordButton)return;
  const language=document.documentElement.lang==='bn'?'bn':'en';
  passwordButton.textContent=passwordInput.type==='text'?passwordLabels[language].hide:passwordLabels[language].show;
}
if(passwordInput&&passwordButton){
  passwordButton.addEventListener('click',()=>{
    const visible=passwordInput.type==='text';
    passwordInput.type=visible?'password':'text';
    passwordButton.setAttribute('aria-pressed',String(!visible));
    updatePasswordLabel();
  });
  document.querySelectorAll('#language,#login-language').forEach(button=>button.addEventListener('click',()=>setTimeout(updatePasswordLabel,0)));
  updatePasswordLabel();
}