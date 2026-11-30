const fs=require('fs');const {chromium}=require('playwright');
(async()=>{
 const path=require('path');const root=path.resolve(__dirname,'../../visuals/src/main/resources/assets/montana/shaders/core')+'/';
 const vertex=fs.readFileSync(root+'snow.vsh','utf8').replace('#version 150','#version 300 es\nprecision highp float;');
 const fragment=fs.readFileSync(root+'snow.fsh','utf8').replace('#version 150','#version 300 es\nprecision highp float;');
 const browser=await chromium.launch({executablePath:process.env.CHROMIUM_PATH||chromium.executablePath(),headless:true,args:['--no-sandbox','--use-gl=angle','--use-angle=swiftshader','--enable-unsafe-swiftshader']});
 const page=await browser.newPage({viewport:{width:640,height:360}});
 await page.setContent('<body style="margin:0"><canvas width="640" height="360"></canvas></body>');
 const result=await page.evaluate(({vertex,fragment})=>{
 const canvas=document.querySelector('canvas'),gl=canvas.getContext('webgl2');if(!gl)throw Error('WebGL2 unavailable');
 const compile=(type,source)=>{let s=gl.createShader(type);gl.shaderSource(s,source);gl.compileShader(s);if(!gl.getShaderParameter(s,gl.COMPILE_STATUS))throw Error(gl.getShaderInfoLog(s));return s;};
 const program=gl.createProgram();gl.attachShader(program,compile(gl.VERTEX_SHADER,vertex));gl.attachShader(program,compile(gl.FRAGMENT_SHADER,fragment));gl.linkProgram(program);if(!gl.getProgramParameter(program,gl.LINK_STATUS))throw Error(gl.getProgramInfoLog(program));gl.useProgram(program);
 const points=[-4,-1,-3,-4,-1,-12,4,-1,-12,-4,-1,-3,4,-1,-12,4,-1,-3];
 let buffer=gl.createBuffer();gl.bindBuffer(gl.ARRAY_BUFFER,buffer);gl.bufferData(gl.ARRAY_BUFFER,new Float32Array(points),gl.STATIC_DRAW);let loc=gl.getAttribLocation(program,'Position');gl.enableVertexAttribArray(loc);gl.vertexAttribPointer(loc,3,gl.FLOAT,false,0,0);
 gl.disableVertexAttribArray(gl.getAttribLocation(program,'Color'));gl.vertexAttrib4f(gl.getAttribLocation(program,'Color'),.70,.75,.83,1);
 let proj=[1.18,0,0,0,0,2.1,0,0,0,0,-1.002,-1,0,0,-.2,0];let ident=[1,0,0,0,0,1,0,0,0,0,1,0,0,0,0,1];gl.uniformMatrix4fv(gl.getUniformLocation(program,'ModelViewMat'),false,ident);gl.uniformMatrix4fv(gl.getUniformLocation(program,'ProjMat'),false,proj);
 gl.uniform4f(gl.getUniformLocation(program,'ColorModulator'),1,1,1,1);gl.uniform4f(gl.getUniformLocation(program,'SnowOrigin'),0,0,0,0);gl.uniform4f(gl.getUniformLocation(program,'SnowLight'),.3,.7,.6,1);
 window.renderMaterial=(wet,ice,glint)=>{gl.clearColor(.045,.06,.10,1);gl.clear(gl.COLOR_BUFFER_BIT);gl.uniform4f(gl.getUniformLocation(program,'SnowMaterial'),wet,ice,glint,1);gl.drawArrays(gl.TRIANGLES,0,6);if(gl.getError()!==gl.NO_ERROR)throw Error('WebGL draw error');};
 return {compile:'pass',link:'pass'};
 },{vertex,fragment});
 for(const [name,wet,ice,glint] of [['fluffy',0,0,0],['sparkle',0,0,1],['wet',1,0,.4],['ice',0,1,.6]]){await page.evaluate(([wet,ice,glint])=>window.renderMaterial(wet,ice,glint),[wet,ice,glint]);await page.screenshot({path:require('path').join(__dirname,'snow-')+name+'.png'});}
 console.log(JSON.stringify(result));await browser.close();
})();
