const fs=require('fs'),path=require('path'),{chromium}=require('playwright');
(async()=>{
 const root=path.resolve(__dirname,'../../visuals/src/main/resources/assets/montana/shaders');
 const data={pattern:fs.readFileSync(root+'/core/pattern.fsh','utf8').replace('#moj_import <montana:patterns.glsl>',fs.readFileSync(root+'/include/patterns.glsl','utf8')),puddle:fs.readFileSync(root+'/core/puddle.fsh','utf8'),vertex:fs.readFileSync(root+'/core/ptc.vsh','utf8')};
 data.beforePattern=fs.readFileSync(path.join(__dirname,'fixtures/pattern.before.fsh.txt'),'utf8').replace('#moj_import <montana:patterns.glsl>',fs.readFileSync(path.join(__dirname,'fixtures/patterns.before.glsl.txt'),'utf8'));
 const browser=await chromium.launch({executablePath:process.env.MONTANA_CHROMIUM||undefined,headless:true,args:['--no-sandbox','--use-angle=swiftshader','--enable-unsafe-swiftshader']});
 try{
  const page=await browser.newPage();await page.setContent('<canvas width="192" height="160"></canvas>');
  const result=await page.evaluate(data=>{
   const canvas=document.querySelector('canvas'),g=canvas.getContext('webgl2',{preserveDrawingBuffer:true});if(!g)throw Error('WebGL2 missing');const W=canvas.width,H=canvas.height;
   const es=s=>s.replace('#version 150','#version 300 es\nprecision highp float;precision highp int;');
   const shader=(kind,s)=>{let v=g.createShader(kind);g.shaderSource(v,s);g.compileShader(v);if(!g.getShaderParameter(v,g.COMPILE_STATUS))throw Error(g.getShaderInfoLog(v));return v;};
   const program=(v,f)=>{let p=g.createProgram();g.attachShader(p,shader(g.VERTEX_SHADER,v));g.attachShader(p,shader(g.FRAGMENT_SHADER,f));g.linkProgram(p);if(!g.getProgramParameter(p,g.LINK_STATUS))throw Error(g.getProgramInfoLog(p));return p;};
   const u=(p,k,...a)=>{const loc=g.getUniformLocation(p,k);if(loc!==null)g['uniform'+a.length+'f'](loc,...a);};
   const matrix=(p,k,a)=>g.uniformMatrix4fv(g.getUniformLocation(p,k),false,new Float32Array(a));
   const bind=(p,n,size,a)=>{let loc=g.getAttribLocation(p,n);if(loc<0)return;const b=g.createBuffer();g.bindBuffer(g.ARRAY_BUFFER,b);g.bufferData(g.ARRAY_BUFFER,new Float32Array(a),g.STREAM_DRAW);g.enableVertexAttribArray(loc);g.vertexAttribPointer(loc,size,g.FLOAT,false,0,0);};
   const pixels=()=>{let a=new Uint8Array(W*H*4);g.readPixels(0,0,W,H,g.RGBA,g.UNSIGNED_BYTE,a);if(g.getError())throw Error('GL read error');return a;};
   const diff=(a,b)=>{let sum=0,count=0,max=0;for(let i=0;i<a.length;i+=4){let d=Math.abs(a[i]-b[i])+Math.abs(a[i+1]-b[i+1])+Math.abs(a[i+2]-b[i+2]);sum+=d;if(d>6)count++;max=Math.max(max,d);}return{meanRGBByteDifference:sum/(W*H*3),changedPixels:count,maxRGBDifference:max};};
   const quad=[-1,-1,1,-1,-1,1,-1,1,1,-1,1,1];
   let p=program('#version 300 es\nin vec2 pos;out vec2 texCoord0;out vec4 vertexColor;out vec3 viewPos;void main(){texCoord0=pos*.5+.5;vertexColor=vec4(1);viewPos=vec3(pos,-2);gl_Position=vec4(pos,0,1);}',es(data.pattern));g.useProgram(p);bind(p,'pos',2,quad);u(p,'ColorModulator',1,1,1,1);u(p,'Pattern',0,1,1,1);u(p,'PatColor1',.31,.55,1,1);u(p,'PatColor2',.13,.83,.93,1);u(p,'PatExtra',.94,.85,1,1);u(p,'EdgeParams',0,0,.05,0);g.viewport(0,0,W,H);
   const modes=[];
   for(let k=0;k<19;k++){
    const draw=t=>{u(p,'Pattern',k,1,1,1);u(p,'Time',t);g.drawArrays(g.TRIANGLES,0,6);return pixels();};const a=draw(.7),b=draw(1.3);let values=[],min=255,max=0;
    for(let y=10;y<H-10;y++)for(let x=10;x<W-10;x++){let i=(y*W+x)*4;let value=(a[i]+a[i+1]+a[i+2])/3;values.push(value);min=Math.min(min,value);max=Math.max(max,value);}let mean=values.reduce((s,x)=>s+x,0)/values.length;let variance=values.reduce((s,x)=>s+(x-mean)**2,0)/values.length;
    if(variance<.3)throw Error('Flat block shader mode '+k+' variance '+variance);modes.push({mode:k,spatialVariance:variance,min,max,motion:diff(a,b)});
   }
   // Legacy saved colours were both white. Verify actual old shader collapses,
   // then verify all current modes remain patterned with the Java-tested fallback palette.
   const spatialRange=a=>{let min=[255,255,255],max=[0,0,0];for(let y=10;y<H-10;y++)for(let x=10;x<W-10;x++)for(let k=0;k<3;k++){let v=a[(y*W+x)*4+k];min[k]=Math.min(min[k],v);max[k]=Math.max(max[k],v);}return Math.max(...max.map((v,k)=>v-min[k]));};
   const baseline=program('#version 300 es\nin vec2 pos;out vec2 texCoord0;out vec4 vertexColor;out vec3 viewPos;void main(){texCoord0=pos*.5+.5;vertexColor=vec4(1);viewPos=vec3(pos,-2);gl_Position=vec4(pos,0,1);}',es(data.beforePattern));g.useProgram(baseline);bind(baseline,'pos',2,quad);u(baseline,'ColorModulator',1,1,1,1);u(baseline,'PatColor1',1,1,1,1);u(baseline,'PatColor2',1,1,1,1);u(baseline,'PatExtra',0,0,0,0);u(baseline,'EdgeParams',0,0,.05,0);u(baseline,'Time',.7);let baselineCollapsed=[];
   for(let k=0;k<19;k++){u(baseline,'Pattern',k,1,1,1);g.drawArrays(g.TRIANGLES,0,6);if(spatialRange(pixels())<2)baselineCollapsed.push(k);}
   if(![0,12,14,16].every(k=>baselineCollapsed.includes(k)))throw Error('Expected prior palette regression not reproduced: '+JSON.stringify(baselineCollapsed));
   g.useProgram(p);bind(p,'pos',2,quad);u(p,'PatColor1',1,1,1,1);u(p,'PatColor2',23/255,51/255,92/255,1);u(p,'Time',.7);let legacyFallback=[];
   for(let k=0;k<19;k++){u(p,'Pattern',k,1,1,1);g.drawArrays(g.TRIANGLES,0,6);let range=spatialRange(pixels());if(range<3)throw Error('Legacy palette remains flat mode '+k);legacyFallback.push({mode:k,maxChannelRange:range});}
   // Synthetic scene: real depth-buffered chequered ground and red/blue/yellow wall.
   const near=.1,far=100,f=1/Math.tan(Math.PI/6),aspect=W/H;
   const proj=[f/aspect,0,0,0,0,f,0,0,0,0,(far+near)/(near-far),-1,0,0,2*far*near/(near-far),0];
   const c=Math.cos(.4),s=Math.sin(.4),view=[1,0,0,0,0,c,s,0,0,-s,c,0,0,-c*1.5+s*3,-s*1.5-c*3,1];
   const target=()=>{let fb=g.createFramebuffer();g.bindFramebuffer(g.FRAMEBUFFER,fb);let color=g.createTexture();g.bindTexture(g.TEXTURE_2D,color);g.texImage2D(g.TEXTURE_2D,0,g.RGBA8,W,H,0,g.RGBA,g.UNSIGNED_BYTE,null);for(let k of [g.TEXTURE_MIN_FILTER,g.TEXTURE_MAG_FILTER])g.texParameteri(g.TEXTURE_2D,k,g.NEAREST);g.texParameteri(g.TEXTURE_2D,g.TEXTURE_WRAP_S,g.CLAMP_TO_EDGE);g.texParameteri(g.TEXTURE_2D,g.TEXTURE_WRAP_T,g.CLAMP_TO_EDGE);g.framebufferTexture2D(g.FRAMEBUFFER,g.COLOR_ATTACHMENT0,g.TEXTURE_2D,color,0);let depth=g.createTexture();g.bindTexture(g.TEXTURE_2D,depth);g.texImage2D(g.TEXTURE_2D,0,g.DEPTH_COMPONENT24,W,H,0,g.DEPTH_COMPONENT,g.UNSIGNED_INT,null);for(let k of [g.TEXTURE_MIN_FILTER,g.TEXTURE_MAG_FILTER])g.texParameteri(g.TEXTURE_2D,k,g.NEAREST);g.texParameteri(g.TEXTURE_2D,g.TEXTURE_WRAP_S,g.CLAMP_TO_EDGE);g.texParameteri(g.TEXTURE_2D,g.TEXTURE_WRAP_T,g.CLAMP_TO_EDGE);g.framebufferTexture2D(g.FRAMEBUFFER,g.DEPTH_ATTACHMENT,g.TEXTURE_2D,depth,0);if(g.checkFramebufferStatus(g.FRAMEBUFFER)!==g.FRAMEBUFFER_COMPLETE)throw Error('Incomplete FBO');return{fb,color,depth};};
   const scene=target(),out=target();g.bindFramebuffer(g.FRAMEBUFFER,scene.fb);g.clearColor(.28,.42,.6,1);g.clear(g.COLOR_BUFFER_BIT|g.DEPTH_BUFFER_BIT);g.enable(g.DEPTH_TEST);g.depthFunc(g.LEQUAL);
   let sceneProgram=program(es(data.vertex),'#version 300 es\nprecision highp float;in vec2 texCoord0;in vec4 vertexColor;in vec3 viewPos;uniform float Wall;out vec4 fragColor;void main(){vec3 col;if(Wall>.5){col=texCoord0.x<0.?vec3(.95,.05,.03):vec3(.03,.12,.95);if(abs(texCoord0.x)<.24)col=vec3(1.,.9,.03);}else{float v=mod(floor(texCoord0.x)+floor(texCoord0.y),2.);col=mix(vec3(.24,.25,.27),vec3(.43,.41,.38),v);}fragColor=vec4(col,1.);}');
   const geometry=(p,positions,uvs)=>{bind(p,'Position',3,positions);bind(p,'UV0',2,uvs);bind(p,'Color',4,Array(positions.length/3).fill([1,1,1,1]).flat());};
   let floor=[-6,0,-10,6,0,-10,-6,0,6,-6,0,6,6,0,-10,6,0,6],floorUv=[-6,-10,6,-10,-6,6,-6,6,6,-10,6,6];
   g.useProgram(sceneProgram);matrix(sceneProgram,'ModelViewMat',view);matrix(sceneProgram,'ProjMat',proj);u(sceneProgram,'Wall',0);geometry(sceneProgram,floor,floorUv);g.drawArrays(g.TRIANGLES,0,6);u(sceneProgram,'Wall',1);geometry(sceneProgram,[-3,0,-3,3,0,-3,-3,3,-3,-3,3,-3,3,0,-3,3,3,-3],[-3,0,3,0,-3,3,-3,3,3,0,3,3]);g.drawArrays(g.TRIANGLES,0,6);
   p=program(es(data.vertex),es(data.puddle));g.useProgram(p);matrix(p,'ModelViewMat',view);matrix(p,'ProjMat',proj);u(p,'ColorModulator',1,1,1,1);u(p,'PuddleParams',1,1,.85,0);u(p,'PuddleParams3',1,1);u(p,'PuddleSize',2);u(p,'SkyColor',.28,.42,.6,1);u(p,'PuddleColor',.7,.85,1,1);
   const drawWet=quality=>{
    g.bindFramebuffer(g.READ_FRAMEBUFFER,scene.fb);g.bindFramebuffer(g.DRAW_FRAMEBUFFER,out.fb);g.blitFramebuffer(0,0,W,H,0,0,W,H,g.COLOR_BUFFER_BIT|g.DEPTH_BUFFER_BIT,g.NEAREST);g.bindFramebuffer(g.FRAMEBUFFER,out.fb);g.useProgram(p);
    g.activeTexture(g.TEXTURE0);g.bindTexture(g.TEXTURE_2D,scene.color);g.uniform1i(g.getUniformLocation(p,'Sampler0'),0);g.activeTexture(g.TEXTURE1);g.bindTexture(g.TEXTURE_2D,scene.depth);g.uniform1i(g.getUniformLocation(p,'Sampler1'),1);u(p,'PuddleParams2',24,1.5,0,quality);u(p,'ReflectionSteps',quality>0?36:quality===0?18:9);
    geometry(p,floor.map((v,i)=>i%3===1?v+.003:v),floorUv);g.enable(g.BLEND);g.blendFunc(g.SRC_ALPHA,g.ONE_MINUS_SRC_ALPHA);g.depthMask(false);g.drawArrays(g.TRIANGLES,0,6);let a=pixels();g.depthMask(true);g.disable(g.BLEND);return a;
   };
   let off=drawWet(-1),low=drawWet(0),high=drawWet(1);let reflectionLow=diff(off,low),reflectionHigh=diff(off,high);
   if(reflectionHigh.changedPixels<20||reflectionHigh.meanRGBByteDifference<.03)throw Error('No real scene reflection: '+JSON.stringify(reflectionHigh));
   const err=g.getError();if(err)throw Error('GL final '+err);
   return{compiledShaders:['pattern with shared include','puddle','ptc vertex'],blockModes:modes,baselineCollapsedModes:baselineCollapsed,legacyFallbackModes:legacyFallback,reflectionLow,reflectionHigh,scope:'Translated GLSL150 -> GLSL300ES executed in software WebGL2. Synthetic textured floor/coloured wall/depth buffers; not Minecraft, Windows, NVIDIA, Iris, or a performance benchmark.'};
  },data);
  const output=path.join(__dirname,'OUT');fs.mkdirSync(output,{recursive:true});fs.writeFileSync(path.join(output,'gpu.json'),JSON.stringify(result,null,2));console.log(JSON.stringify(result,null,2));
 }finally{await browser.close();}
})().catch(e=>{console.error(e);process.exitCode=1;});
