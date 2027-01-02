/* All accounting is performed in Java. JS only visualizes server-calculated values. */
(() => {
  "use strict";
  const money = new Intl.NumberFormat("vi-VN");
  const colors = ["#d97706","#6477c9","#0e7490","#2563eb","#059669","#dc2626","#9333ea","#a16207","#64748b"];
  function canvasContext(canvas) {
    const w = canvas.clientWidth, h = canvas.clientHeight;
    if (!w || !h) return null;
    const dpr = window.devicePixelRatio || 1;
    canvas.width = Math.round(w*dpr); canvas.height = Math.round(h*dpr);
    const ctx = canvas.getContext("2d");
    if (!ctx) return null;
    ctx.setTransform(dpr,0,0,dpr,0,0);
    return {ctx,w,h};
  }
  const revenue = document.getElementById("revenue-chart");
  const points = Array.from(document.querySelectorAll("#revenue-data [data-day]"), e =>
    ({day:e.dataset.day, exact:e.dataset.value, value:Number(e.dataset.value)}))
    .filter(p => Number.isFinite(p.value));
  const tooltip = document.getElementById("revenue-tooltip");
  let geometry = null;
  function drawRevenue() {
    if (!revenue) return;
    const c = canvasContext(revenue);
    if (!c) return;
    const {ctx,w,h} = c;
    const max = Math.max(1,...points.map(p=>p.value));
    const raw = max/4;
    const power = 10**Math.floor(Math.log10(raw));
    const step = Math.max(1, [1,2,2.5,5,10].map(n=>n*power).find(n=>n>=raw) || power*10);
    const peak = Math.ceil(max/step)*step;
    const left = w < 400 ? 54 : 73, right = w-15, top = 16, bottom = h-31;
    const x = i => points.length<=1 ? (left+right)/2 : left+(right-left)*i/(points.length-1);
    const y = v => bottom-(bottom-top)*v/peak;
    geometry={x,left,right};
    ctx.font="11px system-ui";ctx.textBaseline="middle";ctx.textAlign="right";
    for(let v=0;v<=peak+step/100;v+=step) {
      const py=y(v);ctx.strokeStyle="#e6ebf3";ctx.lineWidth=1;
      ctx.beginPath();ctx.moveTo(left,py);ctx.lineTo(right,py);ctx.stroke();
      ctx.fillStyle="#64748b";
      const label=v>=1e9?money.format(v/1e9)+" tỷ":v>=1e6?money.format(v/1e6)+" tr":v>=1e3?money.format(v/1e3)+" k":money.format(v);
      ctx.fillText(label,left-8,py);
    }
    if(!points.length)return;
    const gradient=ctx.createLinearGradient(0,top,0,bottom);gradient.addColorStop(0,"#2459ef35");gradient.addColorStop(1,"#2459ef03");
    ctx.beginPath();ctx.moveTo(x(0),bottom);
    points.forEach((p,i)=>ctx.lineTo(x(i),y(p.value)));
    ctx.lineTo(x(points.length-1),bottom);ctx.closePath();ctx.fillStyle=gradient;ctx.fill();
    ctx.beginPath();points.forEach((p,i)=>i?ctx.lineTo(x(i),y(p.value)):ctx.moveTo(x(i),y(p.value)));
    ctx.strokeStyle="#2459ef";ctx.lineWidth=2.5;ctx.lineJoin="round";ctx.stroke();
    if(points.length<=35) points.forEach((p,i)=>{ctx.beginPath();ctx.arc(x(i),y(p.value),3,0,Math.PI*2);ctx.fillStyle="#2459ef";ctx.fill();});
    ctx.fillStyle="#64748b";ctx.textAlign="center";
    const count=Math.min(points.length,Math.max(2,Math.floor((right-left)/57)));
    const indices=new Set(Array.from({length:count},(_,i)=>count===1?0:Math.round(i*(points.length-1)/(count-1))));
    indices.forEach(i=>ctx.fillText(points[i].day.slice(5).split("-").reverse().join("/"),x(i),bottom+17));
  }
  revenue?.addEventListener("pointermove",event=>{
    if(!points.length||!geometry||!tooltip)return;
    const px=event.clientX-revenue.getBoundingClientRect().left;
    const {left,right,x}=geometry;
    const i=points.length===1?0:Math.max(0,Math.min(points.length-1,Math.round((px-left)/(right-left)*(points.length-1))));
    const p=points[i];
    // Exact integer formatting uses BigInt, never a floating-point currency calculation.
    let exact=p.exact;try{exact=money.format(BigInt(p.exact));}catch{}
    tooltip.textContent=p.day+" · "+exact+" ₫";tooltip.hidden=false;
    tooltip.style.left=Math.max(0,Math.min(x(i)-tooltip.offsetWidth/2,revenue.clientWidth-tooltip.offsetWidth))+"px";
    tooltip.style.top="0px";
  });
  revenue?.addEventListener("pointerleave",()=>{if(tooltip)tooltip.hidden=true;});
  const status=document.getElementById("status-chart");
  const rows=Array.from(document.querySelectorAll("#status-data [data-status-value]"));
  rows.forEach((r,i)=>{r.querySelector(".dash-dot").style.backgroundColor=colors[i%colors.length];});
  function drawStatus(){
    if(!status)return;
    const c=canvasContext(status);if(!c)return;
    const {ctx,w,h}=c,r=Math.min(w,h)/2-15;
    const values=rows.map(e=>Math.max(0,Number(e.dataset.statusValue)||0));
    const total=values.reduce((a,b)=>a+b,0);
    ctx.lineWidth=21;ctx.strokeStyle="#e9eef5";ctx.beginPath();ctx.arc(w/2,h/2,r,0,Math.PI*2);ctx.stroke();
    if(!total)return;
    let angle=-Math.PI/2;
    values.forEach((v,i)=>{if(!v)return;const end=angle+v/total*Math.PI*2;ctx.beginPath();ctx.arc(w/2,h/2,r,angle,end);ctx.strokeStyle=colors[i%colors.length];ctx.stroke();angle=end;});
  }
  const ranks=Array.from(document.querySelectorAll("[data-rank-value]"));
  const maxRank=Math.max(1,...ranks.map(e=>Number(e.dataset.rankValue)||0));
  ranks.forEach(e=>{e.querySelector(".dash-rank-track span").style.width=(Number(e.dataset.rankValue)/maxRank*100)+"%";});
  drawRevenue();drawStatus();
  if(window.ResizeObserver){const observer=new ResizeObserver(()=>{drawRevenue();drawStatus();});if(revenue)observer.observe(revenue);if(status)observer.observe(status);}
  else window.addEventListener("resize",()=>{drawRevenue();drawStatus();});
})();
