document.querySelectorAll('[data-go-back]').forEach(b=>b.addEventListener('click',()=>history.back()));
document.querySelectorAll('form[data-confirm]').forEach(f=>f.addEventListener('submit',e=>{if(!confirm(f.dataset.confirm))e.preventDefault();}));
const script=document.currentScript;
if(script?.dataset.auth==='true'){
 let delay=1000;
 const connect=()=>{const socket=new WebSocket(`${location.protocol==='https:'?'wss':'ws'}://${location.host}/ws/notifications`);
 socket.onopen=()=>{delay=1000;};socket.onmessage=e=>{const box=document.getElementById('live-notice');if(box){box.textContent=e.data;box.classList.remove('d-none');}};
 socket.onclose=()=>{setTimeout(connect,delay);delay=Math.min(delay*2,30000);};};connect();
}

document.querySelectorAll('[data-remove-line]').forEach(b=>b.addEventListener('click',()=>{const f=b.closest('form');f.querySelector('input[name=quantity]').value=0;f.requestSubmit();}));

// Keep the selected quantity when opening the authenticated buy-now page.
document.querySelectorAll('[data-buy-now]').forEach(link=>{
 const quantity=document.getElementById('quantity');
 const update=()=>{const url=new URL(link.href,location.href);url.searchParams.set('quantity',quantity.value);link.href=url.toString();};
 quantity?.addEventListener('input',update);
 link.addEventListener('click',event=>{if(quantity&&!quantity.reportValidity())event.preventDefault();else if(quantity)update();});
});
