// Original ink drawing for the manga theme. Pure black, white and dot tone.
function manga(cv){
 const W=1024,H=600,q=2;cv.width=W*q;cv.height=H*q;const c=cv.getContext('2d');c.scale(q,q);
 let s=7;const R=()=>(s=(s*16807)%2147483647)/2147483647,rr=(a,b)=>a+(b-a)*R();
 const K='#0a0a0a',Wt='#fff';c.lineJoin='round';c.lineCap='round';
 const P=d=>new Path2D(d);
 const fill=(d,f)=>{c.fillStyle=f;c.fill(P(d))};
 const line=(d,w,col=K)=>{c.strokeStyle=col;c.lineWidth=w;c.stroke(P(d));};
 // tapered pen stroke with a slightly shaky edge
 function ink(x0,y0,x1,y1,x2,y2,w,col=K){const n=26,L=[],Rr=[];for(let i=0;i<=n;i++){const t=i/n,a=(1-t)**2,b=2*t*(1-t),d=t*t,x=a*x0+b*x1+d*x2,y=a*y0+b*y1+d*y2,dx=2*(1-t)*(x1-x0)+2*t*(x2-x1),dy=2*(1-t)*(y1-y0)+2*t*(y2-y1),l=Math.hypot(dx,dy)||1,h=w/2*Math.sin(Math.PI*Math.min(1,t*.92+.06))*rr(.8,1.15);L.push([x-dy/l*h,y+dx/l*h]);Rr.unshift([x+dy/l*h,y-dx/l*h])}
  c.fillStyle=col;c.beginPath();L.concat(Rr).forEach((p,i)=>i?c.lineTo(...p):c.moveTo(...p));c.fill()}
 function tone(clip,x0,y0,x1,y1,f,st=6,col=K){c.save();c.clip(P(clip));c.fillStyle=col;let r=0;for(let y=y0;y<y1;y+=st*.7,r++)for(let x=x0+(r%2)*st/2;x<x1;x+=st){const k=f(x,y);if(k>0){c.beginPath();c.arc(x,y,Math.min(k,.75)*st*.62,0,7);c.fill()}}c.restore()}
 c.fillStyle=Wt;c.fillRect(0,0,W,H);
 // focus lines from the edges toward the head
 const fx=250,fy=300;
 for(let i=0;i<250;i++){const a=rr(0,Math.PI*2),far=1100,near=rr(330,600)*(Math.cos(a)>.2?1.15:1),w=rr(.008,.03)*(R()<.18?1.7:.6);c.fillStyle=K;c.beginPath();c.moveTo(fx+Math.cos(a)*near,fy+Math.sin(a)*near*.8);c.lineTo(fx+Math.cos(a-w/2)*far,fy+Math.sin(a-w/2)*far);c.lineTo(fx+Math.cos(a+w/2)*far,fy+Math.sin(a+w/2)*far);c.fill()}
 tone('M0 0H1024V600H0Z',0,330,1024,600,(x,y)=>(y-360)/420,7);

 // ---- saw bar: local axis along the bar
 c.save();c.translate(262,262);c.rotate(-.60);
 const BL=640,bw=47;
 // chain teeth, both edges
 for(const side of[-1,1])for(let x=30;x<BL;x+=46){c.save();c.translate(x,side*bw);c.scale(1,side);
  c.fillStyle=K;c.beginPath();c.moveTo(-4,-6);c.lineTo(44,-6);c.lineTo(44,8);c.lineTo(31,10);c.lineTo(side<0?40:36,34+rr(-3,3));c.lineTo(16,22);c.lineTo(9,9);c.lineTo(-4,8);c.fill();
  c.fillStyle=Wt;c.beginPath();c.moveTo(17,10);c.lineTo(27,10);c.lineTo(33,27);c.lineTo(20,19);c.fill();
  c.beginPath();c.arc(5,1,2.6,0,7);c.arc(37,1,2.6,0,7);c.fill();c.restore()}
 c.fillStyle=Wt;c.fillRect(0,-bw+5,BL,2*bw-10);c.strokeStyle=K;c.lineWidth=5;c.strokeRect(0,-bw+5,BL,2*bw-10);
 c.fillStyle=K;c.beginPath();c.roundRect(70,-9,300,18,9);c.fill();
 for(let i=0;i<46;i++){const x=rr(20,BL-20);ink(x,bw-7,x+6,rr(18,30),x+rr(8,22),rr(8,26),rr(1.5,4))}
 for(let i=0;i<9;i++){const x=rr(60,560);ink(x,-bw+12,x+50,-bw+14,x+rr(70,150),-bw+rr(11,17),2)}
 for(let i=0;i<5;i++){const x=95+i*110;c.beginPath();c.fillStyle=K;c.arc(x,-24,5,0,7);c.fill()}
 // ink running down the steel
 [[40,60],[120,36],[215,52],[330,30]].forEach(([x,w])=>{c.fillStyle=K;c.beginPath();c.moveTo(x,-bw+6);c.quadraticCurveTo(x+w*.2,rr(-8,18),x+w*.45,rr(-4,24));c.quadraticCurveTo(x+w*.6,-26,x+w*.8,-18);c.quadraticCurveTo(x+w,-30,x+w*1.2,-bw+6);c.fill()});
 c.restore();

 // ---- shoulders, shirt, tie
 const body='M-10 600V540C40 500 90 488 128 478L262 470C330 492 400 520 428 600Z';
 fill(body,Wt);line(body,6);
 tone(body,0,470,440,600,(x,y)=>x<120?.55-(x/300):x>330?(x-330)/170:0,6);
 fill('M196 512L232 500L252 526L240 548L262 600H186L214 548Z',K);
 fill('M128 474L206 516L176 560L104 498Z',Wt);line('M128 474L206 516L176 560L104 498Z',5);
 fill('M262 470L222 512L262 556L300 490Z',Wt);line('M262 470L222 512L262 556L300 490Z',5);
 for(let i=0;i<13;i++){const x=rr(20,110);ink(x,600,x+8,570,x+rr(10,40),rr(515,555),rr(2,5))}
 for(let i=0;i<9;i++){const x=rr(300,400);ink(x,600,x-10,572,x-rr(5,34),rr(520,560),rr(2,5))}
 fill('M118 420L252 420L268 482L212 516L118 478Z',K);

 // ---- rear handle
 line('M118 216C30 176 -22 250 6 352C18 402 50 424 92 420',40);line('M118 216C30 176 -22 250 6 352C18 402 50 424 92 420',23,Wt);
 line('M112 222C40 190 -6 258 16 348C26 388 54 408 90 406',7);
 for(let i=0;i<6;i++)line(`M${-8+i*1.5} ${262+i*17}l19 -4`,4);

 // ---- mouth cavity then lower jaw
 fill('M214 330L392 306L380 452L226 440Z',K);
 const jaw='M196 392C240 408 300 430 372 424C384 440 376 470 346 482C290 498 214 488 168 452Z';
 fill(jaw,K);line(jaw,5);
 const tooth=(x,y,w,h,l)=>{c.beginPath();c.moveTo(x,y);c.lineTo(x+w*.5+l,y+h);c.lineTo(x+w,y);c.closePath();c.fillStyle=Wt;c.fill();c.strokeStyle=K;c.lineWidth=3.2;c.stroke();ink(x+w*.62,y+h*.1,x+w*.6+l*.6,y+h*.5,x+w*.52+l,y+h*.85,2.6)};
 for(let i=0;i<8;i++){const t=i/8;tooth(226+t*146,410+Math.sin(t*2.6)*17,22,-(30+((i*5)%3)*11),4)}

 // ---- head housing
 const head='M150 474C96 452 62 402 64 334C66 262 104 204 176 184C222 172 268 178 304 200L372 246C402 266 416 292 412 320C380 332 330 338 286 352C254 362 232 378 218 404C206 430 184 460 150 474Z';
 fill(head,K);line(head,7);
 for(let i=0;i<9;i++){const t=i/9,x=408-t*176,y=320+t*t*62+t*8;tooth(x-24,y-3,25,34+((i*7)%4)*9,-5)}
 // gloss: hard-edged white shapes, the way ink artists leave shine
 fill('M112 268C128 228 166 204 214 200C244 198 268 204 284 212C246 212 206 220 176 238C150 254 134 276 126 304C116 300 108 286 112 268Z',Wt);
 fill('M304 216L366 256C384 268 394 284 396 300C378 278 340 256 296 234Z',Wt);
 fill('M88 330C90 372 104 408 132 432C112 424 82 390 80 344Z',Wt);
 tone(head,70,240,420,470,(x,y)=>{const d=Math.hypot(x-300,y-300)/95;return d<1?(1-d)*.62:0},6,Wt);
 // eye slit
 fill('M254 262L366 292L352 300L290 291Z',Wt);line('M262 282L282 304M284 297L300 314M306 301L318 314',4,Wt);
 // starter cover
 c.lineWidth=5;c.strokeStyle=Wt;c.beginPath();c.arc(172,344,50,0,7);c.stroke();c.lineWidth=2.5;c.beginPath();c.arc(172,344,41,0,7);c.stroke();
 for(let i=0;i<10;i++){const a=i*Math.PI/5+.2;ink(172+Math.cos(a)*15,344+Math.sin(a)*15,172+Math.cos(a+.25)*26,344+Math.sin(a+.25)*26,172+Math.cos(a+.35)*38,344+Math.sin(a+.35)*38,8,Wt)}
 c.fillStyle=Wt;c.beginPath();c.arc(172,344,9,0,7);c.fill();
 // seams and jaw shine
 ink(232,238,240,300,218,372,4,Wt);ink(196,424,190,440,164,460,4,Wt);
 ink(210,462,280,486,352,466,9,Wt);for(let i=0;i<8;i++){const x=226+i*16;ink(x,470,x+4,460,x+3,446,2.5,Wt)}
 for(let i=0;i<22;i++){const a=rr(2.5,4.4),r=rr(100,112);ink(210+Math.cos(a)*r*1.18,318+Math.sin(a)*r*1.1,210+Math.cos(a)*(r+14),318+Math.sin(a)*(r+14),210+Math.cos(a+.05)*(r+rr(26,42)),318+Math.sin(a+.05)*(r+rr(20,36)),3)}
 // drool
 for(const[x,y,h]of[[262,392,26],[318,372,40],[352,366,22]])ink(x,y,x+2,y+h/2,x+1,y+h,3.5,Wt);
 // splatter
 const spl=(x,y,n,sp,big)=>{for(let i=0;i<n;i++){const a=rr(0,7),d=sp*R()**1.6,r=big*(1-d/sp)*rr(.15,1)+.8;c.fillStyle=K;c.beginPath();c.ellipse(x+Math.cos(a)*d,y+Math.sin(a)*d,r*rr(1,1.9),r,a,0,7);c.fill()}};
 spl(420,120,40,120,9);spl(400,470,34,100,8);spl(40,150,22,80,6);spl(600,20,26,110,7);spl(980,590,30,120,10);
}
