const fs=require('fs');const path=require('path');const {chromium}=require('playwright');
(async()=>{
 const root=process.env.MONTANA_ROOT||path.resolve(__dirname,'../..'),dir=root+'/project/visuals/src/main/resources/assets/montana/shaders/core',out=root+'/project/tests';
 const vertex=fs.readFileSync(dir+'/sky.vsh','utf8').replace('#version 150','#version 300 es\nprecision highp float;\nprecision highp int;');
 const fragment=fs.readFileSync(dir+'/sky.fsh','utf8').replace('#version 150','#version 300 es\nprecision highp float;\nprecision highp int;');
 const browser=await chromium.launch({...(process.env.CHROMIUM_PATH?{executablePath:process.env.CHROMIUM_PATH}:{}),headless:true,args:['--no-sandbox','--enable-unsafe-swiftshader','--use-angle=swiftshader','--disable-gpu-sandbox']});
 const page=await browser.newPage();await page.setContent('<canvas width="512" height="288"></canvas>');
 const result=await page.evaluate(({vertex,fragment})=>{
  const canvas=document.querySelector('canvas'),gl=canvas.getContext('webgl2',{antialias:false,preserveDrawingBuffer:true});if(!gl)throw Error('No WebGL2');
  function compile(type,text){const s=gl.createShader(type);gl.shaderSource(s,text);gl.compileShader(s);if(!gl.getShaderParameter(s,gl.COMPILE_STATUS))throw Error(gl.getShaderInfoLog(s));return s;}
  const p=gl.createProgram();gl.attachShader(p,compile(gl.VERTEX_SHADER,vertex));gl.attachShader(p,compile(gl.FRAGMENT_SHADER,fragment));gl.bindAttribLocation(p,0,'Position');gl.linkProgram(p);if(!gl.getProgramParameter(p,gl.LINK_STATUS))throw Error(gl.getProgramInfoLog(p));gl.useProgram(p);
  const buffer=gl.createBuffer();gl.bindBuffer(gl.ARRAY_BUFFER,buffer);gl.bufferData(gl.ARRAY_BUFFER,new Float32Array([-1,-1,1,1,-1,1,-1,1,1,1,1,1]),gl.STATIC_DRAW);gl.enableVertexAttribArray(0);gl.vertexAttribPointer(0,3,gl.FLOAT,false,0,0);
  const uniform={};for(const n of ['InvViewProj','SkyParams','SkyTint','SkyVisual'])uniform[n]=gl.getUniformLocation(p,n);
  const f=1/Math.tan(70*Math.PI/360),aspect=canvas.width/canvas.height,a=-1.0002,b=-.20002;
  const inverse=[aspect/f,0,0,0,0,1/f,0,0,0,0,0,1/b,0,0,-1,a/b];
  function matrix(yaw){const c=Math.cos(yaw),s=Math.sin(yaw),r=[c,0,-s,0,0,1,0,0,s,0,c,0,0,0,0,1],v=[];for(let col=0;col<4;col++)for(let row=0;row<4;row++){let n=0;for(let k=0;k<4;k++)n+=r[k*4+row]*inverse[col*4+k];v[col*4+row]=n;}return v;}
  function render(mode,quality,time=37,yaw=0){gl.uniformMatrix4fv(uniform.InvViewProj,false,new Float32Array(matrix(yaw)));gl.uniform4f(uniform.SkyParams,time,mode,.95,.45);gl.uniform4f(uniform.SkyTint,.56,.75,1,1);gl.uniform4f(uniform.SkyVisual,.75,.70,.3,quality);gl.viewport(0,0,canvas.width,canvas.height);gl.clearColor(0,0,0,1);gl.clear(gl.COLOR_BUFFER_BIT);gl.drawArrays(gl.TRIANGLE_STRIP,0,4);gl.finish();if(gl.getError()!==gl.NO_ERROR)throw Error('GL error');const data=new Uint8Array(canvas.width*canvas.height*4);gl.readPixels(0,0,canvas.width,canvas.height,gl.RGBA,gl.UNSIGNED_BYTE,data);return data;}
  const tests=[];const images=[];for(let mode=0;mode<12;mode++)for(const quality of [.25,.65,1]){const pixels=render(mode,quality);let min=255,max=0,sum=0;for(let i=0;i<pixels.length;i+=4){min=Math.min(min,pixels[i],pixels[i+1],pixels[i+2]);max=Math.max(max,pixels[i],pixels[i+1],pixels[i+2]);sum+=pixels[i]+pixels[i+1]+pixels[i+2];}if(max<=min||sum===0)throw Error('Blank sky mode '+mode);tests.push({mode,quality,min,max});if(mode>=8&&quality===.65)images.push({mode,png:canvas.toDataURL('image/png')});}
  function difference(a,b){let d=0;for(let i=0;i<a.length;i+=4)d+=Math.abs(a[i]-b[i])+Math.abs(a[i+1]-b[i+1])+Math.abs(a[i+2]-b[i+2]);return d;}
  const base=render(8,.65,37,0),animation=difference(base,render(8,.65,97,0)),rotation=difference(base,render(8,.65,37,1.2));if(animation===0||rotation===0)throw Error('Sky not animated or camera/world anchored');
  return {tests,images,animationDifference:animation,rotationDifference:rotation,renderer:gl.getParameter(gl.RENDERER)};
 },{vertex,fragment});
 for(const image of result.images){fs.writeFileSync(out+'/sky-mode-'+image.mode+'.png',Buffer.from(image.png.split(',')[1],'base64'));}delete result.images;
 result.scope='GLSL 150 shader source adapted only for #version and ES precision; compile/link/render in WebGL2 SwiftShader. NOT native Minecraft/OpenGL runtime testing.';
 fs.writeFileSync(out+'/shader-validation.json',JSON.stringify(result,null,2));console.log('PASS shader compile/link + '+result.tests.length+' mode/quality renders; animation='+result.animationDifference+' rotation='+result.rotationDifference);
 await browser.close();
})().catch(e=>{console.error(e);process.exit(1)});
