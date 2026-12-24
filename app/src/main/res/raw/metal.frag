precision highp float;
uniform vec2 res,tilt,place;uniform float t;uniform vec3 A,B,X,ground,dark,mid,light;
mat2 rot(float a){float c=cos(a),n=sin(a);return mat2(c,-n,n,c);}
float ball(vec3 q,float r,float turn){
  float l=length(q);vec3 u=q/max(l,.001);
  float w=.013*sin(q.x*9.+t*.9)*cos(q.z*7.)+.013*sin(q.y*10.-t*.7);
  vec3 g=u*8.;g.xy=rot(t*.06+turn)*g.xy;g+=vec3(.6,1.5,2.4);
  float n=sin(g.x)*sin(g.y)+sin(g.y)*sin(g.z)+sin(g.z)*sin(g.x);
  float s=l-r-w-X.y*n*r*3.4;
  if(X.z<.001)return s;
  vec3 b=q;b.xz=rot(.65+turn+t*.12)*b.xz;b.yz=rot(.55-turn*.6)*b.yz;
  b=abs(b)-r*.66;
  float k=length(max(b,0.))+min(max(b.x,max(b.y,b.z)),0.)-.018;
  return mix(s,k,X.z);
}
float map(vec3 p){
  vec2 f=vec2(sin(t*.5),cos(t*.43))*.016;
  float a=ball(p-vec3(A.xy+f,0.),A.z,.2),b=ball(p-vec3(B.xy-f*1.6,.05),B.z,-.7);
  float k=max(X.x,.001),h=max(k-abs(a-b),0.)/k;
  return min(a,b)-h*h*h*k/6.;
}
vec3 sky(vec3 r){
  float y=r.y+.09*sin(r.x*3.+t*.22);
  vec3 m=mix(dark,mid,smoothstep(-1.,-.35,y));
  m=mix(m,light,smoothstep(-.40,-.10,y)*(1.-smoothstep(-.08,.02,y)));
  m=mix(m,dark,smoothstep(-.03,.05,y)*(1.-smoothstep(.08,.40,y)));
  m=mix(m,mid,smoothstep(.20,.52,y)*(1.-smoothstep(.72,.95,y)));
  m=mix(m,light,smoothstep(.52,.80,y));
  return m;
}
void main(){
  vec2 p=(gl_FragCoord.xy-res*vec2(.5,place.x))/(res.x*place.y);
  float near=map(vec3(p+vec2(-.03,.10),0.));
  vec3 col=mix(ground,ground*ground*.5,(1.-smoothstep(-.14,.22,near))*.55);
  if(map(vec3(p,0.))<.16){
    float z=.62,least=1.;vec3 q=vec3(p,z),hit=q;
    for(int i=0;i<44;i++){
      q.z=z;float d=map(q);if(d<least){least=d;hit=q;}
      if(d<.0012||z<-.45)break;
      z-=d*.82;
    }
    float cover=1.-smoothstep(.0012,.0042,least);
    if(cover>0.){
      q=hit;
      vec2 e=vec2(.0022,-.0022);
      vec3 n=normalize(e.xyy*map(q+e.xyy)+e.yyx*map(q+e.yyx)+e.yxy*map(q+e.yxy)+e.xxx*map(q+e.xxx));
      n=normalize(n+X.z*vec3(.20*sin(q.y*7.+q.x*3.),.34*sin(q.x*6.-q.y*4.+1.),0.));
      n.z=abs(n.z);
      vec3 r=reflect(vec3(0.,0.,-1.),n);
      vec3 m=sky(normalize(r+vec3(tilt.x*.35,.10+tilt.y*.35,0.)));
      float face=clamp(n.z,0.,1.);
      m=mix(m,mid*1.05,.16);
      m=mix(m,mix(ground,mid,.45),pow(1.-face,2.6)*.5);
      m+=light*pow(max(dot(n,normalize(vec3(-.45,.62,.64))),0.),90.)*.85;
      col=mix(col,m,cover);
    }
  }
  gl_FragColor=vec4(col,1.);
}
