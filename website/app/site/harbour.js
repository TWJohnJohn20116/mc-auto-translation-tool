// 港口動態：雲沿用繪圖時的同一套公式往前飄，水面只推動水的像素，帆船單獨起伏。
// 只畫會動的地方，其餘透明，底下仍是原圖；瀏覽器不支援 WebGL2 時維持靜態。
// 遮罩（harbour-mask.webp）：紅＝天空、綠＝水、藍＝船、洋紅＝擋在船前面的東西。

const VERTEX_SHADER = `#version 300 es
in vec2 p;void main(){gl_Position=vec4(p,0,1);}`;

const FRAGMENT_SHADER = `#version 300 es
precision highp float;precision highp int;
uniform sampler2D img,msk,nb,still;uniform highp usampler2D cl;
uniform vec2 res,span;uniform float t;uniform int mode,boat;out vec4 o;
float q(ivec2 a){return float(texelFetch(cl,ivec2(a.y&63,a.x&63),0).r)/65535.;}
bool cell(ivec2 a){return q(a>>1)*.62+q(a)*.38>.70;}
bool cloud(vec2 w){return cell(ivec2(floor(w/vec2(14.,8.))));}
vec3 sky(vec2 f,float T){
  vec3 d=normalize(vec3((f.x-.5)*1.44,(.585-f.y)*.81,-1.));
  float y=max(0.,d.y),az=max(0.,(-d.x*.72-d.z*.69)/max(.05,length(d.xz)));
  float g=.3+.7*az*az,h=exp(-y*11.),m=exp(-y*4.2),n=exp(-y*1.7);
  vec3 c=mix(vec3(.020,.040,.105),vec3(.072,.090,.195),n);
  c=mix(c,vec3(.29,.175,.26),m);
  c=c*(1.-h*g)+vec3(1.,.46,.22)*h*g*1.15;
  if(d.y>=.03){
    bool hit=false;
    if(mode==0){                               // 動態用：沿視線精確走過雲的側面，邊緣才不會有鋸齒
      float k=52./d.y;
      if(k<1100.){
        vec2 S=vec2(14.,8.),w0=(d.xz*k+vec2(900.+T,4000.))/S,w1=(d.xz*(56.5/d.y)+vec2(900.+T,4000.))/S;
        ivec2 a0=ivec2(floor(w0)),a1=ivec2(floor(w1));vec2 b=max(floor(w0),floor(w1)),v=w1-w0,z=vec2(a0.x==a1.x?9.:(b.x-w0.x)/v.x,a0.y==a1.y?9.:(b.y-w0.y)/v.y);
        bool top=cell(a0);
        if(top||cell(a1)||cell(z.x<z.y?ivec2(a1.x,a0.y):ivec2(a0.x,a1.y))){
          float a=max(0.,1.-k/1000.)*.8,l=top?1.:.6;
          c=mix(c,vec3(.50*l*(.4+.9*g),.255*l*(.5+.7*g),.30*l),a);hit=true;}
      }
    }else for(int s=0;s<6;s++){
      float k=(52.+float(s)*.9)/d.y;if(k>1100.)break;
      if(cloud(vec2(d.x*k+900.+T,d.z*k+4000.))){
        float a=max(0.,1.-k/1000.)*.8,l=s==0?1.:.6;
        c=mix(c,vec3(.50*l*(.4+.9*g),.255*l*(.5+.7*g),.30*l),a);hit=true;break;}
    }
    if(!hit&&d.y>.22){
      ivec2 s=ivec2(floor(d.xy/abs(d.z)*420.));
      if(q(ivec2(s.x*7+s.y*13,s.x*3+s.y*29+(s.x>>4)*5))>.9975)c+=.5;}
  }
  c=clamp(c*(2.51*c+.03)/(c*(2.43*c+.59)+.14),0.,1.);
  float l=dot(c,vec3(1./3.));c=clamp(l+(c-l)*1.08,0.,1.);
  return mix(c*12.92,1.055*pow(max(c,1e-6),vec3(1./2.4))-.055,step(.0031308,c));
}
vec3 sky4(vec2 u,float T){
  vec2 e=.25/res;vec3 c=vec3(0);
  for(int i=0;i<4;i++){vec2 k=u+e*vec2(i&1,i>>1)*2.-e;c+=sky(vec2(span.x+span.y*k.x,k.y),T);}
  return c*.25;
}
void main(){
  vec2 u=vec2(gl_FragCoord.x/res.x,1.-gl_FragCoord.y/res.y);
  vec3 m=texture(msk,u).rgb;
  float front=min(m.r,m.b),sk=m.r-front,bt=m.b-front,wa=m.g;
  if(mode==1){o=sk>0.?vec4(sky4(u,0.),1.):vec4(0);return;}
  vec3 c=texture(img,u).rgb;float a=0.;
  if(sk>.004){c+=sk*(sky4(u,t*.55)-texelFetch(still,ivec2(gl_FragCoord.xy),0).rgb);a=1.;}
  if(wa>.98){
    float d=max(.004,u.y-.62),x=(span.x+span.y*u.x)*16.,k=1.1/(d+.03);
    vec2 w=vec2(sin(k*3.1+x*1.3-t*1.25)+.7*sin(k*6.3-x*2.1+t*1.9),.5*sin(k*4.7+x*3.7+t*1.4))*(.0006+d*.011);
    vec2 v=u+w/vec2(span.y,1.);
    c=texture(img,texture(msk,v).g>.98?v:u).rgb;
    c*=1.+.13*sin(k*5.2+x*2.9-t*1.6)*sin(x*4.3+t*.7);a=1.;}
  if(boat==1&&front<.004){
    vec2 px=u*vec2(2560.,1440.);
    if(px.x>424.&&px.x<1066.&&px.y>574.&&px.y<1046.){
      float an=.007*sin(t*.62),b=5.5+3.*sin(t*.9+.6);
      vec2 P=vec2(740.,985.),e=px-P-vec2(0,b);
      e=P+vec2(cos(an)*e.x+sin(an)*e.y,-sin(an)*e.x+cos(an)*e.y);
      vec2 v=e/vec2(2560.,1440.);vec3 n=texture(msk,v).rgb;
      float bm=n.b-min(n.r,n.b);
      if(bt>0.){c=texture(nb,(px-vec2(420.,570.))/vec2(650.,480.)).rgb;a=1.;}
      if(bm>0.){c=mix(c,texture(img,v).rgb,bm);a=1.;}
    }
  }
  o=vec4(clamp(c,0.,1.)*a,a);
}`;

const FRAME_INTERVAL = 32; // 約每秒 30 格
const LOOP_SECONDS = 3258; // 雲的圖案剛好循環一圈
const MAX_WIDTH = 1600;

/** 雲的分布。種子與原圖相同，雲的形狀才會對上。 */
function cloudNoise() {
  const noise = new Uint16Array(4096);
  let seed = 5;
  for (let i = 0; i < noise.length; i += 1) {
    seed = (seed + 0x6d2b79f5) | 0;
    let v = Math.imul(seed ^ (seed >>> 15), 1 | seed);
    v = (v + Math.imul(v ^ (v >>> 7), 61 | v)) ^ v;
    noise[i] = Math.min(65535, Math.round((((v ^ (v >>> 14)) >>> 0) / 4294967296) * 65535));
  }
  return noise;
}

function loadImage(src) {
  return new Promise((resolve, reject) => {
    const image = new Image();
    image.onload = () => resolve(image);
    image.onerror = reject;
    image.src = src;
  });
}

function buildProgram(gl) {
  const program = gl.createProgram();
  for (const [type, source] of [
    [gl.VERTEX_SHADER, VERTEX_SHADER],
    [gl.FRAGMENT_SHADER, FRAGMENT_SHADER],
  ]) {
    const shader = gl.createShader(type);
    gl.shaderSource(shader, source);
    gl.compileShader(shader);
    if (!gl.getShaderParameter(shader, gl.COMPILE_STATUS)) return null;
    gl.attachShader(program, shader);
  }
  gl.linkProgram(program);
  return gl.getProgramParameter(program, gl.LINK_STATUS) ? program : null;
}

/** 在一張港口圖（關燈或亮燈）上面疊一層動態畫布；kind 是 "off" 或 "on"。 */
function createLayer(image, kind) {
  const canvas = document.createElement("canvas");
  const gl = canvas.getContext("webgl2", { antialias: false, depth: false });
  const program = gl && buildProgram(gl);
  if (!program) return null;
  canvas.setAttribute("aria-hidden", "true");
  gl.useProgram(program);
  const uniform = (name) => gl.getUniformLocation(program, name);

  gl.bindBuffer(gl.ARRAY_BUFFER, gl.createBuffer());
  gl.bufferData(gl.ARRAY_BUFFER, new Float32Array([-1, -1, 3, -1, -1, 3]), gl.STATIC_DRAW);
  const position = gl.getAttribLocation(program, "p");
  gl.enableVertexAttribArray(position);
  gl.vertexAttribPointer(position, 2, gl.FLOAT, false, 0, 0);

  const createTexture = (unit, filter) => {
    const texture = gl.createTexture();
    gl.activeTexture(gl.TEXTURE0 + unit);
    gl.bindTexture(gl.TEXTURE_2D, texture);
    gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_MIN_FILTER, filter);
    gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_MAG_FILTER, filter);
    gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_WRAP_S, gl.CLAMP_TO_EDGE);
    gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_WRAP_T, gl.CLAMP_TO_EDGE);
    gl.texImage2D(gl.TEXTURE_2D, 0, gl.RGBA, 1, 1, 0, gl.RGBA, gl.UNSIGNED_BYTE, null);
    return texture;
  };
  // 單元依序是：原圖、遮罩、沒有船的背景、原圖時刻的天空、雲
  ["img", "msk", "nb", "still", "cl"].forEach((name, unit) => gl.uniform1i(uniform(name), unit));
  createTexture(0, gl.LINEAR);
  createTexture(1, gl.LINEAR);
  createTexture(2, gl.LINEAR);
  const blank = createTexture(3, gl.NEAREST);
  const stillSky = createTexture(3, gl.NEAREST);
  createTexture(4, gl.NEAREST);
  gl.texImage2D(
    gl.TEXTURE_2D, 0, gl.R16UI, 64, 64, 0, gl.RED_INTEGER, gl.UNSIGNED_SHORT, cloudNoise(),
  );
  const framebuffer = gl.createFramebuffer();
  const upload = (unit, source) => {
    gl.activeTexture(gl.TEXTURE0 + unit);
    gl.texImage2D(gl.TEXTURE_2D, 0, gl.RGBA, gl.RGBA, gl.UNSIGNED_BYTE, source);
  };

  let ready = false;
  let width = 0;
  let height = 0;
  let latest = 0;

  const pause = () => {
    ready = false;
    canvas.classList.remove("live");
  };

  // 瀏覽器會依視窗換成直式或橫式的圖，每次換圖都要重新載入對應的遮罩
  async function load() {
    latest += 1;
    const job = latest;
    const base = image.currentSrc;
    const portrait = base.includes("harbour-m-");
    const sibling = (name) => loadImage(new URL(name, base).href);
    pause();
    try {
      const [scene, mask, withoutBoat] = await Promise.all([
        loadImage(base),
        sibling(portrait ? "harbour-m-mask.webp" : "harbour-mask.webp"),
        portrait ? null : sibling(`harbour-nb-${kind}.webp`),
      ]);
      if (job !== latest) return;
      upload(0, scene);
      upload(1, mask);
      if (withoutBoat) upload(2, withoutBoat);
      // 直式圖是橫式場景右邊 55% 的裁切，裡面沒有船
      gl.uniform2f(uniform("span"), portrait ? 0.45 : 0, portrait ? 0.55 : 1);
      gl.uniform1i(uniform("boat"), portrait ? 0 : 1);
      width = 0;
      ready = true;
    } catch {
      // 圖片載入失敗就維持靜態
    }
  }

  // 原圖時刻的天空只算一次，之後每格只加上差異
  function renderStillSky() {
    gl.viewport(0, 0, width, height);
    gl.uniform2f(uniform("res"), width, height);
    gl.activeTexture(gl.TEXTURE3);
    gl.bindTexture(gl.TEXTURE_2D, stillSky);
    gl.texImage2D(
      gl.TEXTURE_2D, 0, gl.RGBA, width, height, 0, gl.RGBA, gl.UNSIGNED_BYTE, null,
    );
    gl.bindFramebuffer(gl.FRAMEBUFFER, framebuffer);
    gl.framebufferTexture2D(
      gl.FRAMEBUFFER, gl.COLOR_ATTACHMENT0, gl.TEXTURE_2D, stillSky, 0,
    );
    gl.bindTexture(gl.TEXTURE_2D, blank);
    gl.uniform1i(uniform("mode"), 1);
    gl.drawArrays(gl.TRIANGLES, 0, 3);
    gl.bindFramebuffer(gl.FRAMEBUFFER, null);
    gl.bindTexture(gl.TEXTURE_2D, stillSky);
    gl.uniform1i(uniform("mode"), 0);
  }

  image.addEventListener("load", load);
  if (image.complete && image.naturalWidth) load();
  canvas.addEventListener("webglcontextlost", pause);
  image.closest("picture").after(canvas);
  const time = uniform("t");

  return {
    draw(seconds) {
      if (!ready) return;
      const scale = Math.min(devicePixelRatio || 1, MAX_WIDTH / canvas.offsetWidth);
      const nextWidth = Math.round(canvas.offsetWidth * scale);
      const nextHeight = Math.round(canvas.offsetHeight * scale);
      if (!nextWidth || !nextHeight) return;
      if (nextWidth !== width || nextHeight !== height) {
        width = canvas.width = nextWidth;
        height = canvas.height = nextHeight;
        renderStillSky();
      }
      gl.uniform1f(time, seconds);
      gl.drawArrays(gl.TRIANGLES, 0, 3);
      canvas.classList.add("live");
    },
    remove() {
      latest += 1;
      ready = false;
      image.removeEventListener("load", load);
      canvas.remove();
    },
  };
}

/** 啟動動態，回傳停止函式。捲離首屏時不畫。 */
export function startHarbour(hero, isOn) {
  const [offImage, onImage] = hero.querySelectorAll(".stage img");
  const off = createLayer(offImage, "off");
  const lit = off && createLayer(onImage, "on");
  if (!lit) {
    if (off) off.remove();
    return () => {};
  }
  let visible = true;
  let last = 0;
  let frame = 0;
  const observer = new IntersectionObserver(([entry]) => {
    visible = entry.isIntersecting;
  });
  observer.observe(hero);

  function loop(now) {
    frame = requestAnimationFrame(loop);
    if (!visible || now - last < FRAME_INTERVAL) return;
    last = now;
    const seconds = (now / 1000) % LOOP_SECONDS;
    if (!hero.classList.contains("still")) off.draw(seconds);
    if (isOn()) lit.draw(seconds);
  }
  frame = requestAnimationFrame(loop);
  return () => {
    cancelAnimationFrame(frame);
    observer.disconnect();
    off.remove();
    lit.remove();
  };
}
