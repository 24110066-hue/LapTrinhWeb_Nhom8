// No browser or npm needed. Mock DOM/fetch validates actual chatbot.js control flow.
// It is not a rendered UI or a live server test.
const fs = require('node:fs'), vm = require('node:vm'), path = require('node:path');
const assert = require('node:assert/strict');
class Element {
  constructor(tag='div'){ this.tag=tag; this.children=[]; this.handlers={}; this.attributes={}; this.dataset={}; this.hidden=false; this.value=''; this.disabled=false; }
  append(...children){ for(const c of children){c.parent=this;this.children.push(c);} }
  remove(){ if(this.parent)this.parent.children=this.parent.children.filter(x=>x!==this); }
  addEventListener(event, cb){this.handlers[event]=cb;}
  setAttribute(k,v){this.attributes[k]=v;}
  removeAttribute(k){delete this.attributes[k];}
  focus(){this.focused=true;}
  fire(event, payload={}){return this.handlers[event]?.({preventDefault(){},...payload});}
  requestSubmit(){return this.fire('submit');}
}
const ids=Object.fromEntries(['pc-chatbot','chat-panel','chat-launch','chat-close','chat-form','chat-input','chat-send','chat-messages'].map(x=>[x,new Element()]));
ids['pc-chatbot'].open=false; ids['chat-form'].action='http://pcstore.vn:8080/chatbot/ask'; ids['chat-form'].dataset.apiUrl='http://pcstore.vn:8080/chatbot/message'; ids['chat-form'].dataset.productsUrl='/products/';
const quick=new Element('button'); quick.dataset.chatQuestion='VGA dưới 8 triệu';
const responses=[
  {ok:true,status:200,json:async()=>({mode:'ai',answer:'<script>alert(1)</script>',products:[{id:4,name:'RTX 3060',shop:'PCStore',price:6990000,stock:3}]})},
  {ok:false,status:429,json:async()=>({error:'rate'})},
  {ok:false,status:403,json:async()=>({error:'csrf'})}
];
let calls=0; const requests=[];
const ctx={document:{getElementById:id=>ids[id],createElement:t=>new Element(t),querySelectorAll:()=>[quick]},
  FormData:class {constructor(){return [['_csrf','fixture-token'],['message',ids['chat-input'].value]];}},
  URLSearchParams,AbortController,setTimeout,clearTimeout,Intl,
  fetch:async(url,opts)=>{calls++;requests.push({url,params:opts.body});return responses.shift();}};
vm.runInNewContext(fs.readFileSync(path.join(__dirname,'../src/main/resources/static/assets/chatbot.js'),'utf8'),ctx);
const all=(node)=>[node,...node.children.flatMap(all)];
const msgs=()=>all(ids['chat-messages']);
(async()=>{
  // Native summary toggles details.open; emulate the browser's toggle event.
  ids['pc-chatbot'].open=true; ids['pc-chatbot'].fire('toggle'); assert.equal(ids['chat-input'].focused,true);
  // Use the submit handler directly; quick-button dispatch invokes the same handler.
  ids['chat-input'].value=quick.dataset.chatQuestion; await ids['chat-form'].requestSubmit();
  assert.equal(calls,1);
  assert.equal(requests[0].url,'http://pcstore.vn:8080/chatbot/message');
  assert.equal(requests[0].params.get('_csrf'),'fixture-token');
  assert.equal(requests[0].params.get('message'),'VGA dưới 8 triệu');
  assert.ok(msgs().some(x=>x.textContent==='AI · Ollama'));
  assert.ok(msgs().some(x=>x.textContent==='<script>alert(1)</script>'));
  assert.ok(msgs().some(x=>x.tag==='a'&&x.href==='/products/4'));
  assert.equal(msgs().some(x=>x.tag==='script'),false);
  ids['chat-input'].value='Dưới 6 triệu?';await ids['chat-form'].requestSubmit();
  assert.equal(requests[1].params.get('previousMessage'),'VGA dưới 8 triệu');
  assert.ok(msgs().some(x=>x.textContent?.includes?.('Bạn gửi quá nhiều câu hỏi')));
  ids['chat-input'].value='Có RAM không?';await ids['chat-form'].requestSubmit();
  assert.ok(msgs().some(x=>x.textContent?.includes?.('Phiên đã hết hạn')));
  ids['chat-panel'].fire('keydown',{key:'Escape'});assert.equal(ids['pc-chatbot'].open,false);
  ids['chat-input'].value=' '.repeat(3);await ids['chat-form'].requestSubmit();assert.equal(calls,3);
  assert.equal(ids['chat-send'].disabled,false);
  console.log('PASS mocked DOM/fetch: open, send, CSRF serialization, safe text, real ID link, follow-up, 429, 403, empty input, Escape.');
})().catch(e=>{console.error(e);process.exit(1);});
