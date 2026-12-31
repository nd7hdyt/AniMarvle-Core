/**
 * Animarvle Cloudflare Worker - Turbo Streaming Relay
 * 
 * Provides instantaneous (<1s) adaptive streams for Movies, TV Shows, and Anime.
 * Architecture: Pure Cloudflare Edge Relay.
 * Features:
 *  - Native TweetNaCl SecretBox token encryption for high-speed CDN stream extraction
 *  - VidLink Pro multi-quality (1080p, 720p, 480p, 360p) + multi-language subtitles
 *  - Fast anime adaptive HLS (.m3u8) resolution (HiAnime, Zoro, GogoAnime)
 *  - HTTP 206 Partial Content byte-range proxying (downloads exact 2s slices; no data waste)
 *  - Zero monolithic 4-6 MB/s data leaks (replaces old MKV scrapers)
 *  - Clean 3-server presentation: [Spiral] [Turbo] [FastX]
 *  - Edge Caching (15ms subsequent response times via caches.default)
 *  - 100% Free Tier compatible on Cloudflare Workers ($0/month)
 */

// --- Embedded Pure-JS TweetNaCl ----------------------------------------------
const nacl = (() => {
  const mod = { exports: {} };
  (function(module, exports) {
    (function(i){"use strict";var v=function(r){var t,n=new Float64Array(16);if(r)for(t=0;t<r.length;t++)n[t]=r[t];return n},h=function(r,t){throw new Error("no PRNG")},o=new Uint8Array(16),n=new Uint8Array(32);n[0]=9;var s=v(),u=v([1]),p=v([56129,1]),c=v([30883,4953,19914,30187,55467,16705,2637,112,59544,30585,16505,36039,65139,11119,27886,20995]),y=v([61785,9906,39828,60374,45398,33411,5274,224,53552,61171,33010,6542,64743,22239,55772,9222]),e=v([54554,36645,11616,51542,42930,38181,51040,26924,56412,64982,57905,49316,21502,52590,14035,8553]),a=v([26200,26214,26214,26214,26214,26214,26214,26214,26214,26214,26214,26214,26214,26214,26214,26214]),l=v([41136,18958,6951,50414,58488,44335,6150,12099,55207,15867,153,11085,57099,20417,9344,11139]);function f(r,t,n,e){r[t]=n>>24&255,r[t+1]=n>>16&255,r[t+2]=n>>8&255,r[t+3]=255&n,r[t+4]=e>>24&255,r[t+5]=e>>16&255,r[t+6]=e>>8&255,r[t+7]=255&e}function w(r,t,n,e,o){var i,h=0;for(i=0;i<o;i++)h|=r[t+i]^n[e+i];return(1&h-1>>>8)-1}function b(r,t,n,e){return w(r,t,n,e,16)}function g(r,t,n,e){return w(r,t,n,e,32)}function A(r,t,n,e){void function(r,t,n,e){for(var o,i=255&e[0]|(255&e[1])<<8|(255&e[2])<<16|(255&e[3])<<24,h=255&n[0]|(255&n[1])<<8|(255&n[2])<<16|(255&n[3])<<24,a=255&n[4]|(255&n[5])<<8|(255&n[6])<<16|(255&n[7])<<24,f=255&n[8]|(255&n[9])<<8|(255&n[10])<<16|(255&n[11])<<24,s=255&n[12]|(255&n[13])<<8|(255&n[14])<<16|(255&n[15])<<24,u=255&e[4]|(255&e[5])<<8|(255&e[6])<<16|(255&e[7])<<24,c=255&t[0]|(255&t[1])<<8|(255&t[2])<<16|(255&t[3])<<24,y=255&t[4]|(255&t[5])<<8|(255&t[6])<<16|(255&t[7])<<24,l=255&t[8]|(255&t[9])<<8|(255&t[10])<<16|(255&t[11])<<24,w=255&t[12]|(255&t[13])<<8|(255&t[14])<<16|(255&t[15])<<24,v=255&e[8]|(255&e[9])<<8|(255&e[10])<<16|(255&e[11])<<24,p=255&n[16]|(255&n[17])<<8|(255&n[18])<<16|(255&n[19])<<24,b=255&n[20]|(255&n[21])<<8|(255&n[22])<<16|(255&n[23])<<24,g=255&n[24]|(255&n[25])<<8|(255&n[26])<<16|(255&n[27])<<24,A=255&n[28]|(255&n[29])<<8|(255&n[30])<<16|(255&n[31])<<24,_=255&e[12]|(255&e[13])<<8|(255&e[14])<<16|(255&e[15])<<24,U=i,d=h,E=a,x=f,M=s,m=u,B=c,S=y,k=l,K=w,Y=v,L=p,T=b,z=g,R=A,P=_,N=0;N<20;N+=2)U^=(o=(T^=(o=(k^=(o=(M^=(o=U+T|0)<<7|o>>>25)+U|0)<<9|o>>>23)+M|0)<<13|o>>>19)+k|0)<<18|o>>>14,m^=(o=(d^=(o=(z^=(o=(K^=(o=m+d|0)<<7|o>>>25)+m|0)<<9|o>>>23)+K|0)<<13|o>>>19)+z|0)<<18|o>>>14,Y^=(o=(B^=(o=(E^=(o=(R^=(o=Y+B|0)<<7|o>>>25)+Y|0)<<9|o>>>23)+R|0)<<13|o>>>19)+E|0)<<18|o>>>14,P^=(o=(L^=(o=(S^=(o=(x^=(o=P+L|0)<<7|o>>>25)+P|0)<<9|o>>>23)+x|0)<<13|o>>>19)+S|0)<<18|o>>>14,U^=(o=(x^=(o=(E^=(o=(d^=(o=U+x|0)<<7|o>>>25)+U|0)<<9|o>>>23)+d|0)<<13|o>>>19)+E|0)<<18|o>>>14,m^=(o=(M^=(o=(S^=(o=(B^=(o=m+M|0)<<7|o>>>25)+m|0)<<9|o>>>23)+B|0)<<13|o>>>19)+S|0)<<18|o>>>14,Y^=(o=(K^=(o=(k^=(o=(L^=(o=Y+K|0)<<7|o>>>25)+Y|0)<<9|o>>>23)+L|0)<<13|o>>>19)+k|0)<<18|o>>>14,P^=(o=(R^=(o=(z^=(o=(T^=(o=P+R|0)<<7|o>>>25)+P|0)<<9|o>>>23)+T|0)<<13|o>>>19)+z|0)<<18|o>>>14;U=U+i|0,d=d+h|0,E=E+a|0,x=x+f|0,M=M+s|0,m=m+u|0,B=B+c|0,S=S+y|0,k=k+l|0,K=K+w|0,Y=Y+v|0,L=L+p|0,T=T+b|0,z=z+g|0,R=R+A|0,P=P+_|0,r[0]=U>>>0&255,r[1]=U>>>8&255,r[2]=U>>>16&255,r[3]=U>>>24&255,r[4]=d>>>0&255,r[5]=d>>>8&255,r[6]=d>>>16&255,r[7]=d>>>24&255,r[8]=E>>>0&255,r[9]=E>>>8&255,r[10]=E>>>16&255,r[11]=E>>>24&255,r[12]=x>>>0&255,r[13]=x>>>8&255,r[14]=x>>>16&255,r[15]=x>>>24&255,r[16]=M>>>0&255,r[17]=M>>>8&255,r[18]=M>>>16&255,r[19]=M>>>24&255,r[20]=m>>>0&255,r[21]=m>>>8&255,r[22]=m>>>16&255,r[23]=m>>>24&255,r[24]=B>>>0&255,r[25]=B>>>8&255,r[26]=B>>>16&255,r[27]=B>>>24&255,r[28]=S>>>0&255,r[29]=S>>>8&255,r[30]=S>>>16&255,r[31]=S>>>24&255,r[32]=k>>>0&255,r[33]=k>>>8&255,r[34]=k>>>16&255,r[35]=k>>>24&255,r[36]=K>>>0&255,r[37]=K>>>8&255,r[38]=K>>>16&255,r[39]=K>>>24&255,r[40]=Y>>>0&255,r[41]=Y>>>8&255,r[42]=Y>>>16&255,r[43]=Y>>>24&255,r[44]=L>>>0&255,r[45]=L>>>8&255,r[46]=L>>>16&255,r[47]=L>>>24&255,r[48]=T>>>0&255,r[49]=T>>>8&255,r[50]=T>>>16&255,r[51]=T>>>24&255,r[52]=z>>>0&255,r[53]=z>>>8&255,r[54]=z>>>16&255,r[55]=z>>>24&255,r[56]=R>>>0&255,r[57]=R>>>8&255,r[58]=R>>>16&255,r[59]=R>>>24&255,r[60]=P>>>0&255,r[61]=P>>>8&255,r[62]=P>>>16&255,r[63]=P>>>24&255}(r,t,n,e)}function _(r,t,n,e){void function(r,t,n,e){for(var o,i=255&e[0]|(255&e[1])<<8|(255&e[2])<<16|(255&e[3])<<24,h=255&n[0]|(255&n[1])<<8|(255&n[2])<<16|(255&n[3])<<24,a=255&n[4]|(255&n[5])<<8|(255&n[6])<<16|(255&n[7])<<24,f=255&n[8]|(255&n[9])<<8|(255&n[10])<<16|(255&n[11])<<24,s=255&n[12]|(255&n[13])<<8|(255&n[14])<<16|(255&n[15])<<24,u=255&e[4]|(255&e[5])<<8|(255&e[6])<<16|(255&e[7])<<24,c=255&t[0]|(255&t[1])<<8|(255&t[2])<<16|(255&t[3])<<24,y=255&t[4]|(255&t[5])<<8|(255&t[6])<<16|(255&t[7])<<24,l=255&t[8]|(255&t[9])<<8|(255&t[10])<<16|(255&t[11])<<24,w=255&t[12]|(255&t[13])<<8|(255&t[14])<<16|(255&t[15])<<24,v=255&e[8]|(255&e[9])<<8|(255&e[10])<<16|(255&e[11])<<24,p=255&n[16]|(255&n[17])<<8|(255&n[18])<<16|(255&n[19])<<24,b=255&n[20]|(255&n[21])<<8|(255&n[22])<<16|(255&n[23])<<24,g=255&n[24]|(255&n[25])<<8|(255&n[26])<<16|(255&n[27])<<24,A=255&n[28]|(255&n[29])<<8|(255&n[30])<<16|(255&n[31])<<24,_=255&e[12]|(255&e[13])<<8|(255&e[14])<<16|(255&e[15])<<24,U=0;U<20;U+=2)i^=(o=(b^=(o=(l^=(o=(s^=(o=i+b|0)<<7|o>>>25)+i|0)<<9|o>>>23)+s|0)<<13|o>>>19)+l|0)<<18|o>>>14,u^=(o=(h^=(o=(g^=(o=(w^=(o=u+h|0)<<7|o>>>25)+u|0)<<9|o>>>23)+w|0)<<13|o>>>19)+g|0)<<18|o>>>14,v^=(o=(c^=(o=(a^=(o=(A^=(o=v+c|0)<<7|o>>>25)+v|0)<<9|o>>>23)+A|0)<<13|o>>>19)+a|0)<<18|o>>>14,_^=(o=(p^=(o=(y^=(o=(f^=(o=_+p|0)<<7|o>>>25)+_|0)<<9|o>>>23)+f|0)<<13|o>>>19)+y|0)<<18|o>>>14,i^=(o=(f^=(o=(a^=(o=(h^=(o=i+f|0)<<7|o>>>25)+i|0)<<9|o>>>23)+h|0)<<13|o>>>19)+a|0)<<18|o>>>14,u^=(o=(s^=(o=(y^=(o=(c^=(o=u+s|0)<<7|o>>>25)+u|0)<<9|o>>>23)+c|0)<<13|o>>>19)+y|0)<<18|o>>>14,v^=(o=(w^=(o=(l^=(o=(p^=(o=v+w|0)<<7|o>>>25)+v|0)<<9|o>>>23)+p|0)<<13|o>>>19)+l|0)<<18|o>>>14,_^=(o=(A^=(o=(g^=(o=(b^=(o=_+A|0)<<7|o>>>25)+_|0)<<9|o>>>23)+b|0)<<13|o>>>19)+g|0)<<18|o>>>14;r[0]=i>>>0&255,r[1]=i>>>8&255,r[2]=i>>>16&255,r[3]=i>>>24&255,r[4]=u>>>0&255,r[5]=u>>>8&255,r[6]=u>>>16&255,r[7]=u>>>24&255,r[8]=v>>>0&255,r[9]=v>>>8&255,r[10]=v>>>16&255,r[11]=v>>>24&255,r[12]=_>>>0&255,r[13]=_>>>8&255,r[14]=_>>>16&255,r[15]=_>>>24&255,r[16]=c>>>0&255,r[17]=c>>>8&255,r[18]=c>>>16&255,r[19]=c>>>24&255,r[20]=y>>>0&255,r[21]=y>>>8&255,r[22]=y>>>16&255,r[23]=y>>>24&255,r[24]=l>>>0&255,r[25]=l>>>8&255,r[26]=l>>>16&255,r[27]=l>>>24&255,r[28]=w>>>0&255,r[29]=w>>>8&255,r[30]=w>>>16&255,r[31]=w>>>24&255}(r,t,n,e)}var U=new Uint8Array([101,120,112,97,110,100,32,51,50,45,98,121,116,101,32,107]);function d(r,t,n,e,o,i,h){var a,f,s=new Uint8Array(16),u=new Uint8Array(64);for(f=0;f<16;f++)s[f]=0;for(f=0;f<8;f++)s[f]=i[f];for(;64<=o;){for(A(u,s,h,U),f=0;f<64;f++)r[t+f]=n[e+f]^u[f];for(a=1,f=8;f<16;f++)a=a+(255&s[f])|0,s[f]=255&a,a>>>=8;o-=64,t+=64,e+=64}if(0<o)for(A(u,s,h,U),f=0;f<o;f++)r[t+f]=n[e+f]^u[f];return 0}function E(r,t,n,e,o){var i,h,a=new Uint8Array(16),f=new Uint8Array(64);for(h=0;h<16;h++)a[h]=0;for(h=0;h<8;h++)a[h]=e[h];for(;64<=n;){for(A(f,a,o,U),h=0;h<64;h++)r[t+h]=f[h];for(i=1,h=8;h<16;h++)i=i+(255&a[h])|0,a[h]=255&i,i>>>=8;n-=64,t+=64}if(0<n)for(A(f,a,o,U),h=0;h<n;h++)r[t+h]=f[h];return 0}function x(r,t,n,e,o){var i=new Uint8Array(32);_(i,e,o,U);for(var h=new Uint8Array(8),a=0;a<8;a++)h[a]=e[a+16];return E(r,t,n,h,i)}function M(r,t,n,e,o,i,h){var a=new Uint8Array(32);_(a,i,h,U);for(var f=new Uint8Array(8),s=0;s<8;s++)f[s]=i[s+16];return d(r,t,n,e,o,f,a)}var m=function(r){var t,n,e,o,i,h,a,f;this.buffer=new Uint8Array(16),this.r=new Uint16Array(10),this.h=new Uint16Array(10),this.pad=new Uint16Array(8),this.leftover=0,t=255&r[this.fin=0]|(255&r[1])<<8,this.r[0]=8191&t,n=255&r[2]|(255&r[3])<<8,this.r[1]=8191&(t>>>13|n<<3),e=255&r[4]|(255&r[5])<<8,this.r[2]=7939&(n>>>10|e<<6),o=255&r[6]|(255&r[7])<<8,this.r[3]=8191&(e>>>7|o<<9),i=255&r[8]|(255&r[9])<<8,this.r[4]=255&(o>>>4|i<<12),this.r[5]=i>>>1&8190,h=255&r[10]|(255&r[11])<<8,this.r[6]=8191&(i>>>14|h<<2),a=255&r[12]|(255&r[13])<<8,this.r[7]=8065&(h>>>11|a<<5),f=255&r[14]|(255&r[15])<<8,this.r[8]=8191&(a>>>8|f<<8),this.r[9]=f>>>5&127,this.pad[0]=255&r[16]|(255&r[17])<<8,this.pad[1]=255&r[18]|(255&r[19])<<8,this.pad[2]=255&r[20]|(255&r[21])<<8,this.pad[3]=255&r[22]|(255&r[23])<<8,this.pad[4]=255&r[24]|(255&r[25])<<8,this.pad[5]=255&r[26]|(255&r[27])<<8,this.pad[6]=255&r[28]|(255&r[29])<<8,this.pad[7]=255&r[30]|(255&r[31])<<8};function B(r,t,n,e,o,i){var h=new m(i);return h.update(n,e,o),h.finish(r,t),0}function S(r,t,n,e,o,i){var h=new Uint8Array(16);return B(h,0,n,e,o,i),b(r,t,h,0)}function k(r,t,n,e,o){var i;if(n<32)return-1;for(M(r,0,t,0,n,e,o),B(r,16,r,32,n-32,r),i=0;i<16;i++)r[i]=0;return 0}function K(r,t,n,e,o){var i,h=new Uint8Array(32);if(n<32)return-1;if(x(h,0,32,e,o),0!==S(t,16,t,32,n-32,h))return-1;for(M(r,0,t,0,n,e,o),i=0;i<32;i++)r[i]=0;return 0}function Y(r,t){var n;for(n=0;n<16;n++)r[n]=0|t[n]}function L(r){var t,n,e=1;for(t=0;t<16;t++)n=r[t]+e+65535,e=Math.floor(n/65536),r[t]=n-65536*e;r[0]+=e-1+37*(e-1)}function T(r,t,n){for(var e,o=~(n-1),i=0;i<16;i++)e=o&(r[i]^t[i]),r[i]^=e,t[i]^=e}function z(r,t){var n,e,o,i=v(),h=v();for(n=0;n<16;n++)h[n]=t[n];for(L(h),L(h),L(h),e=0;e<2;e++){for(i[0]=h[0]-65517,n=1;n<15;n++)i[n]=h[n]-65535-(i[n-1]>>16&1),i[n-1]&=65535;i[15]=h[15]-32767-(i[14]>>16&1),o=i[15]>>16&1,i[14]&=65535,T(h,i,1-o)}for(n=0;n<16;n++)r[2*n]=255&h[n],r[2*n+1]=h[n]>>8}function R(r,t){var n=new Uint8Array(32),e=new Uint8Array(32);return z(n,r),z(e,t),g(n,0,e,0)}function P(r){var t=new Uint8Array(32);return z(t,r),1&t[0]}function N(r,t){var n;for(n=0;n<16;n++)r[n]=t[2*n]+(t[2*n+1]<<8);r[15]&=32767}function O(r,t,n){for(var e=0;e<16;e++)r[e]=t[e]+n[e]}function C(r,t,n){for(var e=0;e<16;e++)r[e]=t[e]-n[e]}function F(r,t,n){var e,o,i=0,h=0,a=0,f=0,s=0,u=0,c=0,y=0,l=0,w=0,v=0,p=0,b=0,g=0,A=0,_=0,U=0,d=0,E=0,x=0,M=0,m=0,B=0,S=0,k=0,K=0,Y=0,L=0,T=0,z=0,R=0,P=n[0],N=n[1],O=n[2],C=n[3],F=n[4],I=n[5],Z=n[6],G=n[7],q=n[8],D=n[9],V=n[10],X=n[11],j=n[12],H=n[13],J=n[14],Q=n[15];i+=(e=t[0])*P,h+=e*N,a+=e*O,f+=e*C,s+=e*F,u+=e*I,c+=e*Z,y+=e*G,l+=e*q,w+=e*D,v+=e*V,p+=e*X,b+=e*j,g+=e*H,A+=e*J,_+=e*Q,h+=(e=t[1])*P,a+=e*N,f+=e*O,s+=e*C,u+=e*F,c+=e*I,y+=e*Z,l+=e*G,w+=e*q,v+=e*D,p+=e*V,b+=e*X,g+=e*j,A+=e*H,_+=e*J,U+=e*Q,a+=(e=t[2])*P,f+=e*N,s+=e*O,u+=e*C,c+=e*F,y+=e*I,l+=e*Z,w+=e*G,v+=e*q,p+=e*D,b+=e*V,g+=e*X,A+=e*j,_+=e*H,U+=e*J,d+=e*Q,f+=(e=t[3])*P,s+=e*N,u+=e*O,c+=e*C,y+=e*F,l+=e*I,w+=e*Z,v+=e*G,p+=e*q,b+=e*D,g+=e*V,A+=e*X,_+=e*j,U+=e*H,d+=e*J,E+=e*Q,s+=(e=t[4])*P,u+=e*N,c+=e*O,y+=e*C,l+=e*F,w+=e*I,v+=e*Z,p+=e*G,b+=e*q,g+=e*D,A+=e*V,_+=e*X,U+=e*j,d+=e*H,E+=e*J,x+=e*Q,u+=(e=t[5])*P,c+=e*N,y+=e*O,l+=e*C,w+=e*F,v+=e*I,p+=e*Z,b+=e*G,g+=e*q,A+=e*D,_+=e*V,U+=e*X,d+=e*j,E+=e*H,x+=e*J,M+=e*Q,c+=(e=t[6])*P,y+=e*N,l+=e*O,w+=e*C,v+=e*F,p+=e*I,b+=e*Z,g+=e*G,A+=e*q,_+=e*D,U+=e*V,d+=e*X,E+=e*j,x+=e*H,M+=e*J,m+=e*Q,y+=(e=t[7])*P,l+=e*N,w+=e*O,v+=e*C,p+=e*F,b+=e*I,g+=e*Z,A+=e*G,_+=e*q,U+=e*D,d+=e*V,E+=e*X,x+=e*j,M+=e*H,m+=e*J,B+=e*Q,l+=(e=t[8])*P,w+=e*N,v+=e*O,p+=e*C,b+=e*F,g+=e*I,A+=e*Z,_+=e*G,U+=e*q,d+=e*D,E+=e*V,x+=e*X,M+=e*j,m+=e*H,B+=e*J,S+=e*Q,w+=(e=t[9])*P,v+=e*N,p+=e*O,b+=e*C,g+=e*F,A+=e*I,_+=e*Z,U+=e*G,d+=e*q,E+=e*D,x+=e*V,M+=e*X,m+=e*j,B+=e*H,S+=e*J,k+=e*Q,v+=(e=t[10])*P,p+=e*N,b+=e*O,g+=e*C,A+=e*F,_+=e*I,U+=e*Z,d+=e*G,E+=e*q,x+=e*D,M+=e*V,m+=e*X,B+=e*j,S+=e*H,k+=e*J,K+=e*Q,p+=(e=t[11])*P,b+=e*N,g+=e*O,A+=e*C,_+=e*F,U+=e*I,d+=e*Z,E+=e*G,x+=e*q,M+=e*D,m+=e*V,B+=e*X,S+=e*j,k+=e*H,K+=e*J,Y+=e*Q,b+=(e=t[12])*P,g+=e*N,A+=e*O,_+=e*C,U+=e*F,d+=e*I,E+=e*Z,x+=e*G,M+=e*q,m+=e*D,B+=e*V,S+=e*X,k+=e*j,K+=e*H,Y+=e*J,L+=e*Q,g+=(e=t[13])*P,A+=e*N,_+=e*O,U+=e*C,d+=e*F,E+=e*I,x+=e*Z,M+=e*G,m+=e*q,B+=e*D,S+=e*V,k+=e*X,K+=e*j,Y+=e*H,L+=e*J,T+=e*Q,A+=(e=t[14])*P,_+=e*N,U+=e*O,d+=e*C,E+=e*F,x+=e*I,M+=e*Z,m+=e*G,B+=e*q,S+=e*D,k+=e*V,K+=e*X,Y+=e*j,L+=e*H,T+=e*J,z+=e*Q,_+=(e=t[15])*P,h+=38*(d+=e*O),a+=38*(E+=e*C),f+=38*(x+=e*F),s+=38*(M+=e*I),u+=38*(m+=e*Z),c+=38*(B+=e*G),y+=38*(S+=e*q),l+=38*(k+=e*D),w+=38*(K+=e*V),v+=38*(Y+=e*X),p+=38*(L+=e*j),b+=38*(T+=e*H),g+=38*(z+=e*J),A+=38*(R+=e*Q),i=(e=(i+=38*(U+=e*N))+(o=1)+65535)-65536*(o=Math.floor(e/65536)),h=(e=h+o+65535)-65536*(o=Math.floor(e/65536)),a=(e=a+o+65535)-65536*(o=Math.floor(e/65536)),f=(e=f+o+65535)-65536*(o=Math.floor(e/65536)),s=(e=s+o+65535)-65536*(o=Math.floor(e/65536)),u=(e=u+o+65535)-65536*(o=Math.floor(e/65536)),c=(e=c+o+65535)-65536*(o=Math.floor(e/65536)),y=(e=y+o+65535)-65536*(o=Math.floor(e/65536)),l=(e=l+o+65535)-65536*(o=Math.floor(e/65536)),w=(e=w+o+65535)-65536*(o=Math.floor(e/65536)),v=(e=v+o+65535)-65536*(o=Math.floor(e/65536)),p=(e=p+o+65535)-65536*(o=Math.floor(e/65536)),b=(e=b+o+65535)-65536*(o=Math.floor(e/65536)),g=(e=g+o+65535)-65536*(o=Math.floor(e/65536)),A=(e=A+o+65535)-65536*(o=Math.floor(e/65536)),_=(e=_+o+65535)-65536*(o=Math.floor(e/65536)),i=(e=(i+=o-1+37*(o-1))+(o=1)+65535)-65536*(o=Math.floor(e/65536)),h=(e=h+o+65535)-65536*(o=Math.floor(e/65536)),a=(e=a+o+65535)-65536*(o=Math.floor(e/65536)),f=(e=f+o+65535)-65536*(o=Math.floor(e/65536)),s=(e=s+o+65535)-65536*(o=Math.floor(e/65536)),u=(e=u+o+65535)-65536*(o=Math.floor(e/65536)),c=(e=c+o+65535)-65536*(o=Math.floor(e/65536)),y=(e=y+o+65535)-65536*(o=Math.floor(e/65536)),l=(e=l+o+65535)-65536*(o=Math.floor(e/65536)),w=(e=w+o+65535)-65536*(o=Math.floor(e/65536)),v=(e=v+o+65535)-65536*(o=Math.floor(e/65536)),p=(e=p+o+65535)-65536*(o=Math.floor(e/65536)),b=(e=b+o+65535)-65536*(o=Math.floor(e/65536)),g=(e=g+o+65535)-65536*(o=Math.floor(e/65536)),A=(e=A+o+65535)-65536*(o=Math.floor(e/65536)),_=(e=_+o+65535)-65536*(o=Math.floor(e/65536)),i+=o-1+37*(o-1),r[0]=i,r[1]=h,r[2]=a,r[3]=f,r[4]=s,r[5]=u,r[6]=c,r[7]=y,r[8]=l,r[9]=w,r[10]=v,r[11]=p,r[12]=b,r[13]=g,r[14]=A,r[15]=_}function I(r,t){F(r,t,t)}function Z(r,t){var n,e=v();for(n=0;n<16;n++)e[n]=t[n];for(n=253;0<=n;n--)I(e,e),2!==n&&4!==n&&F(e,e,t);for(n=0;n<16;n++)r[n]=e[n]}function G(r,t){var n,e=v();for(n=0;n<16;n++)e[n]=t[n];for(n=250;0<=n;n--)I(e,e),1!==n&&F(e,e,t);for(n=0;n<16;n++)r[n]=e[n]}function q(r,t,n){var e,o,i=new Uint8Array(32),h=new Float64Array(80),a=v(),f=v(),s=v(),u=v(),c=v(),y=v();for(o=0;o<31;o++)i[o]=t[o];for(i[31]=127&t[31]|64,i[0]&=248,N(h,n),o=0;o<16;o++)f[o]=h[o],u[o]=a[o]=s[o]=0;for(a[0]=u[0]=1,o=254;0<=o;--o)T(a,f,e=i[o>>>3]>>>(7&o)&1),T(s,u,e),O(c,a,s),C(a,a,s),O(s,f,u),C(f,f,u),I(u,c),I(y,a),F(a,s,a),F(s,f,c),O(c,a,s),C(a,a,s),I(f,a),C(s,u,y),F(a,s,p),O(a,a,u),F(s,s,a),F(a,u,y),F(u,f,h),I(f,c),T(a,f,e),T(s,u,e);for(o=0;o<16;o++)h[o+16]=a[o],h[o+32]=s[o],h[o+48]=f[o],h[o+64]=u[o];var l=h.subarray(32),w=h.subarray(16);return Z(l,l),F(w,w,l),z(r,w),0}function D(r,t){return q(r,t,n)}function V(r,t){return h(t,32),D(r,t)}function X(r,t,n){var e=new Uint8Array(32);return q(e,n,t),_(r,o,e,U)}m.prototype.blocks=function(r,t,n){for(var e,o,i,h,a,f,s,u,c,y,l,w,v,p,b,g,A,_,U,d=this.fin?0:2048,E=this.h[0],x=this.h[1],M=this.h[2],m=this.h[3],B=this.h[4],S=this.h[5],k=this.h[6],K=this.h[7],Y=this.h[8],L=this.h[9],T=this.r[0],z=this.r[1],R=this.r[2],P=this.r[3],N=this.r[4],O=this.r[5],C=this.r[6],F=this.r[7],I=this.r[8],Z=this.r[9];16<=n;)y=c=0,y+=(E+=8191&(e=255&r[t+0]|(255&r[t+1])<<8))*T,y+=(x+=8191&(e>>>13|(o=255&r[t+2]|(255&r[t+3])<<8)<<3))*(5*Z),y+=(M+=8191&(o>>>10|(i=255&r[t+4]|(255&r[t+5])<<8)<<6))*(5*I),y+=(m+=8191&(i>>>7|(h=255&r[t+6]|(255&r[t+7])<<8)<<9))*(5*F),c=(y+=(B+=8191&(h>>>4|(a=255&r[t+8]|(255&r[t+9])<<8)<<12))*(5*C))>>>13,y&=8191,y+=(S+=a>>>1&8191)*(5*O),y+=(k+=8191&(a>>>14|(f=255&r[t+10]|(255&r[t+11])<<8)<<2))*(5*N),y+=(K+=8191&(f>>>11|(s=255&r[t+12]|(255&r[t+13])<<8)<<5))*(5*P),y+=(Y+=8191&(s>>>8|(u=255&r[t+14]|(255&r[t+15])<<8)<<8))*(5*R),l=c+=(y+=(L+=u>>>5|d)*(5*z))>>>13,l+=E*z,l+=x*T,l+=M*(5*Z),l+=m*(5*I),c=(l+=B*(5*F))>>>13,l&=8191,l+=S*(5*C),l+=k*(5*O),l+=K*(5*N),l+=Y*(5*P),c+=(l+=L*(5*R))>>>13,l&=8191,w=c,w+=E*R,w+=x*z,w+=M*T,w+=m*(5*Z),c=(w+=B*(5*I))>>>13,w&=8191,w+=S*(5*F),w+=k*(5*C),w+=K*(5*O),w+=Y*(5*N),v=c+=(w+=L*(5*P))>>>13,v+=E*P,v+=x*R,v+=M*z,v+=m*T,c=(v+=B*(5*Z))>>>13,v&=8191,v+=S*(5*I),v+=k*(5*F),v+=K*(5*C),v+=Y*(5*O),p=c+=(v+=L*(5*N))>>>13,p+=E*N,p+=x*P,p+=M*R,p+=m*z,c=(p+=B*T)>>>13,p&=8191,p+=S*(5*Z),p+=k*(5*I),p+=K*(5*F),p+=Y*(5*C),b=c+=(p+=L*(5*O))>>>13,b+=E*O,b+=x*N,b+=M*P,b+=m*R,c=(b+=B*z)>>>13,b&=8191,b+=S*T,b+=k*(5*Z),b+=K*(5*I),b+=Y*(5*F),g=c+=(b+=L*(5*C))>>>13,g+=E*C,g+=x*O,g+=M*N,g+=m*P,c=(g+=B*R)>>>13,g&=8191,g+=S*z,g+=k*T,g+=K*(5*Z),g+=Y*(5*I),A=c+=(g+=L*(5*F))>>>13,A+=E*F,A+=x*C,A+=M*O,A+=m*N,c=(A+=B*P)>>>13,A&=8191,A+=S*R,A+=k*z,A+=K*T,A+=Y*(5*Z),_=c+=(A+=L*(5*I))>>>13,_+=E*I,_+=x*F,_+=M*C,_+=m*O,c=(_+=B*N)>>>13,_&=8191,_+=S*P,_+=k*R,_+=K*z,_+=Y*T,U=c+=(_+=L*(5*Z))>>>13,U+=E*Z,U+=x*I,U+=M*F,U+=m*C,c=(U+=B*O)>>>13,U&=8191,U+=S*N,U+=k*P,U+=K*R,U+=Y*z,E=y=8191&(c=(c=((c+=(U+=L*T)>>>13)<<2)+c|0)+(y&=8191)|0),x=l+=c>>>=13,M=w&=8191,m=v&=8191,B=p&=8191,S=b&=8191,k=g&=8191,K=A&=8191,Y=_&=8191,L=U&=8191,t+=16,n-=16;this.h[0]=E,this.h[1]=x,this.h[2]=M,this.h[3]=m,this.h[4]=B,this.h[5]=S,this.h[6]=k,this.h[7]=K,this.h[8]=Y,this.h[9]=L},m.prototype.finish=function(r,t){var n,e,o,i,h=new Uint16Array(10);if(this.leftover){for(i=this.leftover,this.buffer[i++]=1;i<16;i++)this.buffer[i]=0;this.fin=1,this.blocks(this.buffer,0,16)}for(n=this.h[1]>>>13,this.h[1]&=8191,i=2;i<10;i++)this.h[i]+=n,n=this.h[i]>>>13,this.h[i]&=8191;for(this.h[0]+=5*n,n=this.h[0]>>>13,this.h[0]&=8191,this.h[1]+=n,n=this.h[1]>>>13,this.h[1]&=8191,this.h[2]+=n,h[0]=this.h[0]+5,n=h[0]>>>13,h[0]&=8191,i=1;i<10;i++)h[i]=this.h[i]+n,n=h[i]>>>13,h[i]&=8191;for(h[9]-=8192,e=(1^n)-1,i=0;i<10;i++)h[i]&=e;for(e=~e,i=0;i<10;i++)this.h[i]=this.h[i]&e|h[i];for(this.h[0]=65535&(this.h[0]|this.h[1]<<13),this.h[1]=65535&(this.h[1]>>>3|this.h[2]<<10),this.h[2]=65535&(this.h[2]>>>6|this.h[3]<<7),this.h[3]=65535&(this.h[3]>>>9|this.h[4]<<4),this.h[4]=65535&(this.h[4]>>>12|this.h[5]<<1|this.h[6]<<14),this.h[5]=65535&(this.h[6]>>>2|this.h[7]<<11),this.h[6]=65535&(this.h[7]>>>5|this.h[8]<<8),this.h[7]=65535&(this.h[8]>>>8|this.h[9]<<5),o=this.h[0]+this.pad[0],this.h[0]=65535&o,i=1;i<8;i++)o=(this.h[i]+this.pad[i]|0)+(o>>>16)|0,this.h[i]=65535&o;r[t+0]=this.h[0]>>>0&255,r[t+1]=this.h[0]>>>8&255,r[t+2]=this.h[1]>>>0&255,r[t+3]=this.h[1]>>>8&255,r[t+4]=this.h[2]>>>0&255,r[t+5]=this.h[2]>>>8&255,r[t+6]=this.h[3]>>>0&255,r[t+7]=this.h[3]>>>8&255,r[t+8]=this.h[4]>>>0&255,r[t+9]=this.h[4]>>>8&255,r[t+10]=this.h[5]>>>0&255,r[t+11]=this.h[5]>>>8&255,r[t+12]=this.h[6]>>>0&255,r[t+13]=this.h[6]>>>8&255,r[t+14]=this.h[7]>>>0&255,r[t+15]=this.h[7]>>>8&255},m.prototype.update=function(r,t,n){var e,o;if(this.leftover){for(n<(o=16-this.leftover)&&(o=n),e=0;e<o;e++)this.buffer[this.leftover+e]=r[t+e];if(n-=o,t+=o,this.leftover+=o,this.leftover<16)return;this.blocks(this.buffer,0,16),this.leftover=0}if(16<=n&&(o=n-n%16,this.blocks(r,t,o),t+=o,n-=o),n){for(e=0;e<n;e++)this.buffer[this.leftover+e]=r[t+e];this.leftover+=n}};var j=k,H=K;var J=[1116352408,3609767458,1899447441,602891725,3049323471,3964484399,3921009573,2173295548,961987163,4081628472,1508970993,3053834265,2453635748,2937671579,2870763221,3664609560,3624381080,2734883394,310598401,1164996542,607225278,1323610764,1426881987,3590304994,1925078388,4068182383,2162078206,991336113,2614888103,633803317,3248222580,3479774868,3835390401,2666613458,4022224774,944711139,264347078,2341262773,604807628,2007800933,770255983,1495990901,1249150122,1856431235,1555081692,3175218132,1996064986,2198950837,2554220882,3999719339,2821834349,766784016,2952996808,2566594879,3210313671,3203337956,3336571891,1034457026,3584528711,2466948901,113926993,3758326383,338241895,168717936,666307205,1188179964,773529912,1546045734,1294757372,1522805485,1396182291,2643833823,1695183700,2343527390,1986661051,1014477480,2177026350,1206759142,2456956037,344077627,2730485921,1290863460,2820302411,3158454273,3259730800,3505952657,3345764771,106217008,3516065817,3606008344,3600352804,1432725776,4094571909,1467031594,275423344,851169720,430227734,3100823752,506948616,1363258195,659060556,3750685593,883997877,3785050280,958139571,3318307427,1322822218,3812723403,1537002063,2003034995,1747873779,3602036899,1955562222,1575990012,2024104815,1125592928,2227730452,2716904306,2361852424,442776044,2428436474,593698344,2756734187,3733110249,3204031479,2999351573,3329325298,3815920427,3391569614,3928383900,3515267271,566280711,3940187606,3454069534,4118630271,4000239992,116418474,1914138554,174292421,2731055270,289380356,3203993006,460393269,320620315,685471733,587496836,852142971,1086792851,1017036298,365543100,1126000580,2618297676,1288033470,3409855158,1501505948,4234509866,1607167915,987167468,1816402316,1246189591];function Q(r,t,n,e){for(var o,i,h,a,f,s,u,c,y,l,w,v,p,b,g,A,_,U,d,E,x,M,m,B,S=new Int32Array(16),k=new Int32Array(16),K=r[0],Y=r[1],L=r[2],T=r[3],z=r[4],R=r[5],P=r[6],N=r[7],O=t[0],C=t[1],F=t[2],I=t[3],Z=t[4],G=t[5],q=t[6],D=t[7],V=0;128<=e;){for(_=0;_<16;_++)U=8*_+V,S[_]=n[U+0]<<24|n[U+1]<<16|n[U+2]<<8|n[U+3],k[_]=n[U+4]<<24|n[U+5]<<16|n[U+6]<<8|n[U+7];for(_=0;_<80;_++)if(o=Y,i=L,h=T,c=C,y=F,l=I,x=65535&(E=D),M=E>>>16,m=65535&(d=N),B=d>>>16,x+=65535&(E=((w=Z)>>>14|(a=z)<<18)^(Z>>>18|z<<14)^(z>>>9|Z<<23)),M+=E>>>16,m+=65535&(d=(z>>>14|Z<<18)^(z>>>18|Z<<14)^(Z>>>9|z<<23)),B+=d>>>16,x+=65535&(E=Z&(v=G)^~Z&(p=q)),M+=E>>>16,m+=65535&(d=z&(f=R)^~z&(s=P)),B+=d>>>16,d=J[2*_],x+=65535&(E=J[2*_+1]),M+=E>>>16,m+=65535&d,B+=d>>>16,d=S[_%16],M+=(E=k[_%16])>>>16,m+=65535&d,B+=d>>>16,m+=(M+=(x+=65535&E)>>>16)>>>16,x=65535&(E=A=65535&x|M<<16),M=E>>>16,m=65535&(d=g=65535&m|(B+=m>>>16)<<16),B=d>>>16,x+=65535&(E=(O>>>28|K<<4)^(K>>>2|O<<30)^(K>>>7|O<<25)),M+=E>>>16,m+=65535&(d=(K>>>28|O<<4)^(O>>>2|K<<30)^(O>>>7|K<<25)),B+=d>>>16,M+=(E=O&C^O&F^C&F)>>>16,m+=65535&(d=K&Y^K&L^Y&L),B+=d>>>16,u=65535&(m+=(M+=(x+=65535&E)>>>16)>>>16)|(B+=m>>>16)<<16,b=65535&x|M<<16,x=65535&(E=l),M=E>>>16,m=65535&(d=h),B=d>>>16,M+=(E=A)>>>16,m+=65535&(d=g),B+=d>>>16,Y=K,L=o,T=i,z=h=65535&(m+=(M+=(x+=65535&E)>>>16)>>>16)|(B+=m>>>16)<<16,R=a,P=f,N=s,K=u,C=O,F=c,I=y,Z=l=65535&x|M<<16,G=w,q=v,D=p,O=b,_%16==15)for(U=0;U<16;U++)d=S[U],x=65535&(E=k[U]),M=E>>>16,m=65535&d,B=d>>>16,d=S[(U+9)%16],x+=65535&(E=k[(U+9)%16]),M+=E>>>16,m+=65535&d,B+=d>>>16,g=S[(U+1)%16],x+=65535&(E=((A=k[(U+1)%16])>>>1|g<<31)^(A>>>8|g<<24)^(A>>>7|g<<25)),M+=E>>>16,m+=65535&(d=(g>>>1|A<<31)^(g>>>8|A<<24)^g>>>7),B+=d>>>16,g=S[(U+14)%16],M+=(E=((A=k[(U+14)%16])>>>19|g<<13)^(g>>>29|A<<3)^(A>>>6|g<<26))>>>16,m+=65535&(d=(g>>>19|A<<13)^(A>>>29|g<<3)^g>>>6),B+=d>>>16,B+=(m+=(M+=(x+=65535&E)>>>16)>>>16)>>>16,S[U]=65535&m|B<<16,k[U]=65535&x|M<<16;x=65535&(E=O),M=E>>>16,m=65535&(d=K),B=d>>>16,d=r[0],M+=(E=t[0])>>>16,m+=65535&d,B+=d>>>16,B+=(m+=(M+=(x+=65535&E)>>>16)>>>16)>>>16,r[0]=K=65535&m|B<<16,t[0]=O=65535&x|M<<16,x=65535&(E=C),M=E>>>16,m=65535&(d=Y),B=d>>>16,d=r[1],M+=(E=t[1])>>>16,m+=65535&d,B+=d>>>16,B+=(m+=(M+=(x+=65535&E)>>>16)>>>16)>>>16,r[1]=Y=65535&m|B<<16,t[1]=C=65535&x|M<<16,x=65535&(E=F),M=E>>>16,m=65535&(d=L),B=d>>>16,d=r[2],M+=(E=t[2])>>>16,m+=65535&d,B+=d>>>16,B+=(m+=(M+=(x+=65535&E)>>>16)>>>16)>>>16,r[2]=L=65535&m|B<<16,t[2]=F=65535&x|M<<16,x=65535&(E=I),M=E>>>16,m=65535&(d=T),B=d>>>16,d=r[3],M+=(E=t[3])>>>16,m+=65535&d,B+=d>>>16,B+=(m+=(M+=(x+=65535&E)>>>16)>>>16)>>>16,r[3]=T=65535&m|B<<16,t[3]=I=65535&x|M<<16,x=65535&(E=Z),M=E>>>16,m=65535&(d=z),B=d>>>16,d=r[4],M+=(E=t[4])>>>16,m+=65535&d,B+=d>>>16,B+=(m+=(M+=(x+=65535&E)>>>16)>>>16)>>>16,r[4]=z=65535&m|B<<16,t[4]=Z=65535&x|M<<16,x=65535&(E=G),M=E>>>16,m=65535&(d=R),B=d>>>16,d=r[5],M+=(E=t[5])>>>16,m+=65535&d,B+=d>>>16,B+=(m+=(M+=(x+=65535&E)>>>16)>>>16)>>>16,r[5]=R=65535&m|B<<16,t[5]=G=65535&x|M<<16,x=65535&(E=q),M=E>>>16,m=65535&(d=P),B=d>>>16,d=r[6],M+=(E=t[6])>>>16,m+=65535&d,B+=d>>>16,B+=(m+=(M+=(x+=65535&E)>>>16)>>>16)>>>16,r[6]=P=65535&m|B<<16,t[6]=q=65535&x|M<<16,x=65535&(E=D),M=E>>>16,m=65535&(d=N),B=d>>>16,d=r[7],M+=(E=t[7])>>>16,m+=65535&d,B+=d>>>16,B+=(m+=(M+=(x+=65535&E)>>>16)>>>16)>>>16,r[7]=N=65535&m|B<<16,t[7]=D=65535&x|M<<16,V+=128,e-=128}return e}function W(r,t,n){var e,o=new Int32Array(8),i=new Int32Array(8),h=new Uint8Array(256),a=n;for(o[0]=1779033703,o[1]=3144134277,o[2]=1013904242,o[3]=2773480762,o[4]=1359893119,o[5]=2600822924,o[6]=528734635,o[7]=1541459225,i[0]=4089235720,i[1]=2227873595,i[2]=4271175723,i[3]=1595750129,i[4]=2917565137,i[5]=725511199,i[6]=4215389547,i[7]=327033209,Q(o,i,t,n),n%=128,e=0;e<n;e++)h[e]=t[a-n+e];for(h[n]=128,h[(n=256-128*(n<112?1:0))-9]=0,f(h,n-8,a/536870912|0,a<<3),Q(o,i,h,n),e=0;e<8;e++)f(r,8*e,o[e],i[e]);return 0}function $(r,t){var n=v(),e=v(),o=v(),i=v(),h=v(),a=v(),f=v(),s=v(),u=v();C(n,r[1],r[0]),C(u,t[1],t[0]),F(n,n,u),O(e,r[0],r[1]),O(u,t[0],t[1]),F(e,e,u),F(o,r[3],t[3]),F(o,o,y),F(i,r[2],t[2]),O(i,i,i),C(h,e,n),C(a,i,o),O(f,i,o),O(s,e,n),F(r[0],h,a),F(r[1],s,f),F(r[2],f,a),F(r[3],h,s)}function rr(r,t,n){var e;for(e=0;e<4;e++)T(r[e],t[e],n)}function tr(r,t){var n=v(),e=v(),o=v();Z(o,t[2]),F(n,t[0],o),F(e,t[1],o),z(r,e),r[31]^=P(n)<<7}function nr(r,t,n){var e,o;for(Y(r[0],s),Y(r[1],u),Y(r[2],u),Y(r[3],s),o=255;0<=o;--o)rr(r,t,e=n[o/8|0]>>(7&o)&1),$(t,r),$(r,r),rr(r,t,e)}function er(r,t){var n=[v(),v(),v(),v()];Y(n[0],e),Y(n[1],a),Y(n[2],u),F(n[3],e,a),nr(r,n,t)}function or(r,t,n){var e,o=new Uint8Array(64),i=[v(),v(),v(),v()];for(n||h(t,32),W(o,t,32),o[0]&=248,o[31]&=127,o[31]|=64,er(i,o),tr(r,i),e=0;e<32;e++)t[e+32]=r[e];return 0}var ir=new Float64Array([237,211,245,92,26,99,18,88,214,156,247,162,222,249,222,20,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,16]);function hr(r,t){var n,e,o,i;for(e=63;32<=e;--e){for(n=0,o=e-32,i=e-12;o<i;++o)t[o]+=n-16*t[e]*ir[o-(e-32)],n=Math.floor((t[o]+128)/256),t[o]-=256*n;t[o]+=n,t[e]=0}for(o=n=0;o<32;o++)t[o]+=n-(t[31]>>4)*ir[o],n=t[o]>>8,t[o]&=255;for(o=0;o<32;o++)t[o]-=n*ir[o];for(e=0;e<32;e++)t[e+1]+=t[e]>>8,r[e]=255&t[e]}function ar(r){var t,n=new Float64Array(64);for(t=0;t<64;t++)n[t]=r[t];for(t=0;t<64;t++)r[t]=0;hr(r,n)}function fr(r,t,n,e){var o,i,h=new Uint8Array(64),a=new Uint8Array(64),f=new Uint8Array(64),s=new Float64Array(64),u=[v(),v(),v(),v()];W(h,e,32),h[0]&=248,h[31]&=127,h[31]|=64;var c=n+64;for(o=0;o<n;o++)r[64+o]=t[o];for(o=0;o<32;o++)r[32+o]=h[32+o];for(W(f,r.subarray(32),n+32),ar(f),er(u,f),tr(r,u),o=32;o<64;o++)r[o]=e[o];for(W(a,r,n+64),ar(a),o=0;o<64;o++)s[o]=0;for(o=0;o<32;o++)s[o]=f[o];for(o=0;o<32;o++)for(i=0;i<32;i++)s[o+i]+=a[o]*h[i];return hr(r.subarray(32),s),c}function sr(r,t,n,e){var o,i=new Uint8Array(32),h=new Uint8Array(64),a=[v(),v(),v(),v()],f=[v(),v(),v(),v()];if(n<64)return-1;if(function(r,t){var n=v(),e=v(),o=v(),i=v(),h=v(),a=v(),f=v();if(Y(r[2],u),N(r[1],t),I(o,r[1]),F(i,o,c),C(o,o,r[2]),O(i,r[2],i),I(h,i),I(a,h),F(f,a,h),F(n,f,o),F(n,n,i),G(n,n),F(n,n,o),F(n,n,i),F(n,n,i),F(r[0],n,i),I(e,r[0]),F(e,e,i),R(e,o)&&F(r[0],r[0],l),I(e,r[0]),F(e,e,i),R(e,o))return 1;P(r[0])===t[31]>>7&&C(r[0],s,r[0]),F(r[3],r[0],r[1])}(f,e))return-1;for(o=0;o<n;o++)r[o]=t[o];for(o=0;o<32;o++)r[o+32]=e[o];if(W(h,r,n),ar(h),nr(a,f,h),er(f,t.subarray(32)),$(a,f),tr(i,a),n-=64,g(t,0,i,0)){for(o=0;o<n;o++)r[o]=0;return-1}for(o=0;o<n;o++)r[o]=t[o+64];return n}function ur(r,t){if(32!==r.length)throw new Error("bad key size");if(24!==t.length)throw new Error("bad nonce size")}function cr(){for(var r=0;r<arguments.length;r++)if(!(arguments[r]instanceof Uint8Array))throw new TypeError("unexpected type, use Uint8Array")}function yr(r){for(var t=0;t<r.length;t++)r[t]=0}i.lowlevel={crypto_core_hsalsa20:_,crypto_stream_xor:M,crypto_stream:x,crypto_stream_salsa20_xor:d,crypto_stream_salsa20:E,crypto_onetimeauth:B,crypto_onetimeauth_verify:S,crypto_verify_16:b,crypto_verify_32:g,crypto_secretbox:k,crypto_secretbox_open:K,crypto_scalarmult:q,crypto_scalarmult_base:D,crypto_box_beforenm:X,crypto_box_afternm:j,crypto_box:function(r,t,n,e,o,i){var h=new Uint8Array(32);return X(h,o,i),j(r,t,n,e,h)},crypto_box_open:function(r,t,n,e,o,i){var h=new Uint8Array(32);return X(h,o,i),H(r,t,n,e,h)},crypto_box_keypair:V,crypto_hash:W,crypto_sign:fr,crypto_sign_keypair:or,crypto_sign_open:sr,crypto_secretbox_KEYBYTES:32,crypto_secretbox_NONCEBYTES:24,crypto_secretbox_ZEROBYTES:32,crypto_secretbox_BOXZEROBYTES:16,crypto_scalarmult_BYTES:32,crypto_scalarmult_SCALARBYTES:32,crypto_box_PUBLICKEYBYTES:32,crypto_box_SECRETKEYBYTES:32,crypto_box_BEFORENMBYTES:32,crypto_box_NONCEBYTES:24,crypto_box_ZEROBYTES:32,crypto_box_BOXZEROBYTES:16,crypto_sign_BYTES:64,crypto_sign_PUBLICKEYBYTES:32,crypto_sign_SECRETKEYBYTES:64,crypto_sign_SEEDBYTES:32,crypto_hash_BYTES:64,gf:v,D:c,L:ir,pack25519:z,unpack25519:N,M:F,A:O,S:I,Z:C,pow2523:G,add:$,set25519:Y,modL:hr,scalarmult:nr,scalarbase:er},i.randomBytes=function(r){var t=new Uint8Array(r);return h(t,r),t},i.secretbox=function(r,t,n){cr(r,t,n),ur(n,t);for(var e=new Uint8Array(32+r.length),o=new Uint8Array(e.length),i=0;i<r.length;i++)e[i+32]=r[i];return k(o,e,e.length,t,n),o.subarray(16)},i.secretbox.open=function(r,t,n){cr(r,t,n),ur(n,t);for(var e=new Uint8Array(16+r.length),o=new Uint8Array(e.length),i=0;i<r.length;i++)e[i+16]=r[i];return e.length<32||0!==K(o,e,e.length,t,n)?null:o.subarray(32)},i.secretbox.keyLength=32,i.secretbox.nonceLength=24,i.secretbox.overheadLength=16,i.scalarMult=function(r,t){if(cr(r,t),32!==r.length)throw new Error("bad n size");if(32!==t.length)throw new Error("bad p size");var n=new Uint8Array(32);return q(n,r,t),n},i.scalarMult.base=function(r){if(cr(r),32!==r.length)throw new Error("bad n size");var t=new Uint8Array(32);return D(t,r),t},i.scalarMult.scalarLength=32,i.scalarMult.groupElementLength=32,i.box=function(r,t,n,e){var o=i.box.before(n,e);return i.secretbox(r,t,o)},i.box.before=function(r,t){cr(r,t),function(r,t){if(32!==r.length)throw new Error("bad public key size");if(32!==t.length)throw new Error("bad secret key size")}(r,t);var n=new Uint8Array(32);return X(n,r,t),n},i.box.after=i.secretbox,i.box.open=function(r,t,n,e){var o=i.box.before(n,e);return i.secretbox.open(r,t,o)},i.box.open.after=i.secretbox.open,i.box.keyPair=function(){var r=new Uint8Array(32),t=new Uint8Array(32);return V(r,t),{publicKey:r,secretKey:t}},i.box.keyPair.fromSecretKey=function(r){if(cr(r),32!==r.length)throw new Error("bad secret key size");var t=new Uint8Array(32);return D(t,r),{publicKey:t,secretKey:new Uint8Array(r)}},i.box.publicKeyLength=32,i.box.secretKeyLength=32,i.box.sharedKeyLength=32,i.box.nonceLength=24,i.box.overheadLength=i.secretbox.overheadLength,i.sign=function(r,t){if(cr(r,t),64!==t.length)throw new Error("bad secret key size");var n=new Uint8Array(64+r.length);return fr(n,r,r.length,t),n},i.sign.open=function(r,t){if(cr(r,t),32!==t.length)throw new Error("bad public key size");var n=new Uint8Array(r.length),e=sr(n,r,r.length,t);if(e<0)return null;for(var o=new Uint8Array(e),i=0;i<o.length;i++)o[i]=n[i];return o},i.sign.detached=function(r,t){for(var n=i.sign(r,t),e=new Uint8Array(64),o=0;o<e.length;o++)e[o]=n[o];return e},i.sign.detached.verify=function(r,t,n){if(cr(r,t,n),64!==t.length)throw new Error("bad signature size");if(32!==n.length)throw new Error("bad public key size");var e,o=new Uint8Array(64+r.length),i=new Uint8Array(64+r.length);for(e=0;e<64;e++)o[e]=t[e];for(e=0;e<r.length;e++)o[e+64]=r[e];return 0<=sr(i,o,o.length,n)},i.sign.keyPair=function(){var r=new Uint8Array(32),t=new Uint8Array(64);return or(r,t),{publicKey:r,secretKey:t}},i.sign.keyPair.fromSecretKey=function(r){if(cr(r),64!==r.length)throw new Error("bad secret key size");for(var t=new Uint8Array(32),n=0;n<t.length;n++)t[n]=r[32+n];return{publicKey:t,secretKey:new Uint8Array(r)}},i.sign.keyPair.fromSeed=function(r){if(cr(r),32!==r.length)throw new Error("bad seed size");for(var t=new Uint8Array(32),n=new Uint8Array(64),e=0;e<32;e++)n[e]=r[e];return or(t,n,!0),{publicKey:t,secretKey:n}},i.sign.publicKeyLength=32,i.sign.secretKeyLength=64,i.sign.seedLength=32,i.sign.signatureLength=64,i.hash=function(r){cr(r);var t=new Uint8Array(64);return W(t,r,r.length),t},i.hash.hashLength=64,i.verify=function(r,t){return cr(r,t),0!==r.length&&0!==t.length&&(r.length===t.length&&0===w(r,0,t,0,r.length))},i.setPRNG=function(r){h=r},function(){var o="undefined"!=typeof crypto?crypto:null;o&&o.getRandomValues&&i.setPRNG(function(r,t){var n,e=new Uint8Array(t);for(n=0;n<t;n+=65536)o.getRandomValues(e.subarray(n,n+Math.min(t-n,65536)));for(n=0;n<t;n++)r[n]=e[n];yr(e)})}()})(exports);
  })(mod, mod.exports);
  return mod.exports;
})();

const VIDLINK_KEY_HEX = "c75136c5668bbfe65a7ecad431a745db68b5f381555b38d8f6c699449cf11fcd";
const VIDLINK_KEY = hexToBytes(VIDLINK_KEY_HEX);
const VIDLINK_NONCE = new Uint8Array(24);
const TMDB_API_KEY = "db4ff5546d1b35981cc4715cdd5f27f7";

async function fetchWithTimeout(url, options = {}, ms = 3500) {
  const controller = new AbortController();
  const timeout = setTimeout(() => controller.abort(), ms);
  try {
    return await fetch(url, { ...options, signal: controller.signal });
  } finally {
    clearTimeout(timeout);
  }
}

const ALLOWED_STREAM_DOMAINS = [
  // Video and stream providers used across built-in sources
  "hakunaymatata.com",
  "vidlink.pro",
  "anitaku.to",
  "anitaku.so",
  "anitaku.pe",
  "anitaku.bz",
  "animahd.org",
  "multiembed.mov",
  "2embed.cc",
  "videasy.net",
  "donghuastream.org",
  "hentaini.com",
  "hentaimama.io",
  "animesex.club",
  "clean-tube-player.com",
  "gdvid.net",
  "gdvid.pro",
  "gdvid.xyz",
  "gdvid.com",
  "gdvid.info",
  "yesterdaymail.com",
  "yesterdaymail.xyz",
  "videoprov.com",
  "pelisplushd.to",
  "pelisplus.lat",
  "pelisplus.icu",
  "asiancinema.me",
  "pinoymoviepedia.ru",
  // Video hosting & file hosts
  "video-gen.xyz",
  "driveseed.org",
  "fastdl.workers.dev",
  "hubcloud.club",
  "hubcloud.lat",
  "gdtot.lat",
  "gdtot.pro",
  // Specific dedicated CDN subnets (BunnyCDN edges for hakunaymatata/vidlink)
  "b-cdn.net",
  "bunnycdn.com",
  // AniKoto & MegaPlay (Onyx)
  "megaplay.buzz",
  "megap.shiora.top",
  "shiora.top",
  "emeralddrift.world",
  "anipixcdn.co",
  "nekostream.site",
  "anikoto.net",
  "anikoto.me",
  "anikoto.bz",
  "anikototv.to",
  // KissKH & Asian Dramas (Velvet)
  "kisskh.co",
  "kisskh.do",
  "kisskh.id",
  "kisskh.is",
  "kisskh.la",
  "kisskh.ovh",
  "cdnvideo11.shop",
  "dembed1.com",
  "sbplay2.xyz",
  "script.google.com",
  "script.googleusercontent.com",
  // Miru AniGoGo (Animex.one) & Subtitle CDNs
  "graphql.animex.one",
  "pp.animex.one",
  "animex.one",
  "megavid.se",
  "playeng.animeapps.top",
  "hc6kp.mysubsplay.com",
  "subst.krussdomi.com",
  // Verified resolver / subtitle CDN hosts
  "fetch.nexabloom.top"
];

const LANGUAGE_META = {
  en: { name: "English",    flag: "\ud83c\uddfa\ud83c\uddf8" },
  ja: { name: "Japanese",   flag: "\ud83c\uddef\ud83c\uddf5" },
  ko: { name: "Korean",     flag: "\ud83c\uddf0\ud83c\uddf7" },
  tr: { name: "Turkish",    flag: "\ud83c\uddf9\ud83c\uddf7" },
  es: { name: "Spanish",    flag: "\ud83c\uddea\ud83c\uddf8" },
  hi: { name: "Hindi",      flag: "\ud83c\uddee\ud83c\uddf3" },
  de: { name: "German",     flag: "\ud83c\udde9\ud83c\uddea" },
  fr: { name: "French",     flag: "\ud83c\uddeb\ud83c\uddf7" },
  ru: { name: "Russian",    flag: "\ud83c\uddf7\ud83c\uddfa" },
  pt: { name: "Portuguese", flag: "\ud83c\udde7\ud83c\uddf7" },
  ar: { name: "Arabic",     flag: "\ud83c\uddf8\ud83c\udde6" },
  it: { name: "Italian",    flag: "\ud83c\uddee\ud83c\uddf9" },
  zh: { name: "Chinese",    flag: "\ud83c\udde8\ud83c\uddf3" },
  ta: { name: "Tamil",      flag: "\ud83c\uddee\ud83c\uddf3" },
  te: { name: "Telugu",     flag: "\ud83c\uddee\ud83c\uddf3" },
  ur: { name: "Urdu",       flag: "\ud83c\uddf5\ud83c\uddf0" },
  bn: { name: "Bengali",    flag: "\ud83c\udde7\ud83c\udde9" },
  ml: { name: "Malayalam",  flag: "\ud83c\uddee\ud83c\uddf3" },
  kn: { name: "Kannada",    flag: "\ud83c\uddee\ud83c\uddf3" }
};

function getLanguageMeta(langCodeOrName, fallbackCode = "en") {
  const norm = (langCodeOrName || "").toLowerCase().trim();
  if (LANGUAGE_META[norm]) return { code: norm, ...LANGUAGE_META[norm] };
  for (const [code, meta] of Object.entries(LANGUAGE_META)) {
    if (meta.name.toLowerCase() === norm) return { code, ...meta };
  }
  return { code: fallbackCode, ...(LANGUAGE_META[fallbackCode] || LANGUAGE_META.en) };
}

const ISO_TO_NAME = {
  en: "English",
  ja: "Japanese",
  hi: "Hindi",
  tr: "Turkish",
  ko: "Korean",
  zh: "Chinese",
  es: "Spanish",
  fr: "French",
  de: "German",
  it: "Italian",
  pt: "Portuguese",
  ru: "Russian",
  ar: "Arabic",
  ta: "Tamil",
  te: "Telugu",
  ur: "Urdu",
  bn: "Bengali",
  ml: "Malayalam",
  kn: "Kannada",
  id: "Indonesian",
  th: "Thai",
  vi: "Vietnamese",
  pl: "Polish"
};

// Map spoken language names to ISO-639-1 codes for PlayerViewModel.rebuildAudioOptions()
const LANG_CODE_MAP = {
  english: "en",
  spanish: "es",
  hindi: "hi",
  german: "de",
  french: "fr",
  russian: "ru",
  portuguese: "pt",
  arabic: "ar",
  italian: "it",
  japanese: "ja",
  korean: "ko",
  chinese: "zh",
  turkish: "tr",
  tamil: "ta",
  telugu: "te",
  urdu: "ur",
  bengali: "bn",
  malayalam: "ml",
  kannada: "kn",
  indonesian: "id",
  thai: "th",
  vietnamese: "vi",
  polish: "pl"
};

function resolveLanguagePair(langInput, defaultLang = "English") {
  if (!langInput) {
    const code = LANG_CODE_MAP[defaultLang.toLowerCase()] || "en";
    return { name: defaultLang, code: code };
  }
  const clean = langInput.trim().toLowerCase();
  if (ISO_TO_NAME[clean]) {
    return { name: ISO_TO_NAME[clean], code: clean };
  }
  if (LANG_CODE_MAP[clean]) {
    const code = LANG_CODE_MAP[clean];
    const name = ISO_TO_NAME[code] || (clean.charAt(0).toUpperCase() + clean.slice(1));
    return { name: name, code: code };
  }
  return {
    name: clean.charAt(0).toUpperCase() + clean.slice(1),
    code: clean.slice(0, 2)
  };
}

function parseIpv4ToInt(host) {
  if (!/^\d{1,3}(\.\d{1,3}){3}$/.test(host)) return null;
  const parts = host.split(".");
  let out = 0;
  for (const part of parts) {
    // Reject octal-like leading zeros (e.g. 0177) to match strict decimal IPv4
    if (part.length > 1 && part.startsWith("0")) return null;
    const n = Number(part);
    if (!Number.isInteger(n) || n < 0 || n > 255) return null;
    out = ((out << 8) | n) >>> 0;
  }
  return out;
}

function isNonCanonicalNumericIp(host) {
  // Single integer (2130706433), hex (0x7f000001), or leading-zero dotted forms
  if (/^(0x[0-9a-f]+|\d+)$/i.test(host)) return true;
  if (/^\d+(\.\d+){1,2}$/.test(host)) return true;
  if (/^(0[0-7]+|0x[0-9a-f]+)(\.(0[0-7]+|0x[0-9a-f]+|\d+)){1,3}$/i.test(host)) return true;
  return false;
}

function isPrivateIpv4Int(ip) {
  const inCidr = (net, bits) => {
    const mask = bits === 0 ? 0 : (0xffffffff << (32 - bits)) >>> 0;
    return ((ip & mask) >>> 0) === (net >>> 0);
  };
  return (
    inCidr(0x00000000, 8) ||   // 0.0.0.0/8 (this network)
    inCidr(0x0a000000, 8) ||   // 10.0.0.0/8 (RFC 1918)
    inCidr(0x64400000, 10) ||  // 100.64.0.0/10 (CGNAT RFC 6598)
    inCidr(0x7f000000, 8) ||   // 127.0.0.0/8 (loopback)
    inCidr(0xa9fe0000, 16) ||  // 169.254.0.0/16 (link-local / cloud metadata)
    inCidr(0xac100000, 12) ||  // 172.16.0.0/12 (RFC 1918)
    inCidr(0xc0000000, 24) ||  // 192.0.0.0/24 (IETF protocol)
    inCidr(0xc0000200, 24) ||  // 192.0.2.0/24 (TEST-NET-1)
    inCidr(0xc0a80000, 16) ||  // 192.168.0.0/16 (RFC 1918)
    inCidr(0xc6120000, 15) ||  // 198.18.0.0/15 (benchmarking)
    inCidr(0xc6336400, 24) ||  // 198.51.100.0/24 (TEST-NET-2)
    inCidr(0xcb007100, 24) ||  // 203.0.113.0/24 (TEST-NET-3)
    inCidr(0xe0000000, 4)      // 224.0.0.0/4 + 240.0.0.0/4 (multicast + reserved)
  );
}

function parseIpv6ToHextets(rawHost) {
  let addr = rawHost;
  if (addr.startsWith("[") && addr.endsWith("]")) {
    addr = addr.slice(1, -1);
  }
  const zoneIdx = addr.indexOf("%");
  if (zoneIdx !== -1) addr = addr.slice(0, zoneIdx);
  if (!addr.includes(":")) return null;

  const doubleColonCount = (addr.match(/::/g) || []).length;
  if (doubleColonCount > 1) return null;

  const halves = addr.split("::");
  const parsePart = (part, isTail) => {
    if (!part) return [];
    const tokens = part.split(":");
    const out = [];
    for (let i = 0; i < tokens.length; i++) {
      const tok = tokens[i];
      if (!tok) return null;
      if (tok.includes(".")) {
        if (!isTail || i !== tokens.length - 1) return null;
        const v4 = parseIpv4ToInt(tok);
        if (v4 === null) return null;
        out.push((v4 >>> 16) & 0xffff, v4 & 0xffff);
      } else {
        if (!/^[0-9a-f]{1,4}$/i.test(tok)) return null;
        out.push(parseInt(tok, 16));
      }
    }
    return out;
  };

  const left = parsePart(halves[0], halves.length === 1);
  const right = halves.length === 2 ? parsePart(halves[1], true) : [];
  if (!left || !right) return null;

  if (halves.length === 1) {
    if (left.length !== 8) return null;
    return Uint16Array.from(left);
  }
  const missing = 8 - (left.length + right.length);
  if (missing < 1) return null;
  return Uint16Array.from([...left, ...new Array(missing).fill(0), ...right]);
}

function isPrivateIpv6Hextets(h) {
  const allZeroPrefix = (count) => {
    for (let i = 0; i < count; i++) if (h[i] !== 0) return false;
    return true;
  };
  // ::/128 (unspecified) or ::1/128 (loopback)
  if (allZeroPrefix(7) && (h[7] === 0 || h[7] === 1)) return true;
  // ::ffff:0:0/96 (IPv4-mapped IPv6)
  if (allZeroPrefix(5) && h[5] === 0xffff) {
    const v4 = ((h[6] << 16) | h[7]) >>> 0;
    return isPrivateIpv4Int(v4);
  }
  // ::/96 (deprecated IPv4-compatible IPv6)
  if (allZeroPrefix(6)) {
    const v4 = ((h[6] << 16) | h[7]) >>> 0;
    return isPrivateIpv4Int(v4);
  }
  // 64:ff9b::/96 (NAT64 well-known prefix) or 64:ff9b:1::/48 (local NAT64)
  if (h[0] === 0x0064 && h[1] === 0xff9b && ((h[2] === 0 && h[3] === 0 && h[4] === 0 && h[5] === 0) || h[2] === 0x0001)) {
    const v4 = ((h[6] << 16) | h[7]) >>> 0;
    return isPrivateIpv4Int(v4);
  }
  // fc00::/7 (Unique Local Address: fc00..fdff)
  if ((h[0] & 0xfe00) === 0xfc00) return true;
  // fe80::/10 (Link-local)
  if ((h[0] & 0xffc0) === 0xfe80) return true;
  // fec0::/10 (Deprecated site-local)
  if ((h[0] & 0xffc0) === 0xfec0) return true;
  // 2001:db8::/32 (Documentation)
  if (h[0] === 0x2001 && h[1] === 0x0db8) return true;
  // ff00::/8 (Multicast)
  if ((h[0] & 0xff00) === 0xff00) return true;
  return false;
}

function isPrivateOrBlockedHost(urlString) {
  try {
    const u = new URL(urlString);
    if (u.protocol !== "http:" && u.protocol !== "https:") return true;
    const rawHost = u.hostname.toLowerCase();
    const host = rawHost.replace(/^\[|\]$/g, "");
    if (!host) return true;

    if (
      host === "localhost" ||
      host.endsWith(".localhost") ||
      host.endsWith(".local") ||
      host.endsWith(".internal") ||
      host === "metadata.google.internal" ||
      host === "instance-data" ||
      host.endsWith(".")
    ) {
      return true;
    }

    if (isNonCanonicalNumericIp(host)) return true;

    const v4 = parseIpv4ToInt(host);
    if (v4 !== null) {
      return isPrivateIpv4Int(v4);
    }

    if (rawHost.startsWith("[") || host.includes(":")) {
      const h = parseIpv6ToHextets(rawHost);
      // Fail closed on any malformed IPv6 literal
      return h === null ? true : isPrivateIpv6Hextets(h);
    }

    return false;
  } catch (_) {
    return true;
  }
}

const CHROME_133_UA = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/133.0.0.0 Safari/537.36";

function buildChrome133Headers(referer = "", origin = "", extra = {}) {
  const headers = {
    "User-Agent": CHROME_133_UA,
    "Accept": "*/*",
    "Accept-Language": "en-US,en;q=0.9",
    "sec-ch-ua": '"Not(A:Brand";v="99", "Google Chrome";v="133", "Chromium";v="133"',
    "sec-ch-ua-mobile": "?0",
    "sec-ch-ua-platform": '"Windows"',
    "Sec-Fetch-Dest": "empty",
    "Sec-Fetch-Mode": "cors",
    "Sec-Fetch-Site": "cross-site",
    ...extra
  };
  if (referer) headers["Referer"] = referer;
  if (origin) headers["Origin"] = origin;
  return headers;
}

async function fetchWithChrome403Retry(targetUrl, baseHeaders, timeoutMs, isSigned, extraOptions = {}) {
  const initial = await fetchWithManualRedirects(targetUrl, {
    ...extraOptions,
    headers: baseHeaders
  }, timeoutMs, 3, isSigned);

  if (initial.response.status === 403 || initial.response.status === 401) {
    try {
      const targetOrigin = new URL(initial.finalUrl || targetUrl).origin;
      const retryHeaders = {
        ...baseHeaders,
        "Referer": `${targetOrigin}/`,
        "Sec-Fetch-Site": "same-origin"
      };
      delete retryHeaders["Origin"];
      const retry = await fetchWithManualRedirects(initial.finalUrl || targetUrl, {
        ...extraOptions,
        headers: retryHeaders
      }, timeoutMs, 3, isSigned);
      if (retry.response.ok || retry.response.status === 206) {
        try { await initial.response.body?.cancel(); } catch (_) {}
        return retry;
      }
      try { await retry.response.body?.cancel(); } catch (_) {}
    } catch (_) {}
  }
  return initial;
}

// --- Server-Side Expiring HMAC-SHA256 Proxy Signing -------------------------
// Tokens bind endpoint + target URL + referer + origin + expiry using Cloudflare secret env.PROXY_SECRET.
const DEFAULT_PROXY_TTL_SECONDS = 8 * 60 * 60; // 8h covers 30m JSON cache + pause/resume + downloads
/** @type {string | null} */
let _ephemeralIsolateSecret = null;
/** @type {string | null} */
let _cachedSecretStr = null;
/** @type {CryptoKey | null} */
let _cachedCryptoKey = null;

function getProxySecret(env) {
  if (env && typeof env.PROXY_SECRET === "string" && env.PROXY_SECRET.length >= 16) {
    return env.PROXY_SECRET;
  }
  if (!_ephemeralIsolateSecret) {
    // Generate lazily inside a request handler; Cloudflare Workers forbids getRandomValues() in global scope.
    const bytes = new Uint8Array(32);
    crypto.getRandomValues(bytes);
    _ephemeralIsolateSecret = Array.from(bytes, b => b.toString(16).padStart(2, "0")).join("");
  }
  return _ephemeralIsolateSecret;
}

async function getHmacKey(env) {
  const secret = getProxySecret(env);
  if (_cachedCryptoKey && _cachedSecretStr === secret) {
    return _cachedCryptoKey;
  }
  const key = await crypto.subtle.importKey(
    "raw",
    new TextEncoder().encode(secret),
    { name: "HMAC", hash: "SHA-256" },
    false,
    ["sign", "verify"]
  );
  _cachedSecretStr = secret;
  _cachedCryptoKey = key;
  return key;
}

function toBase64Url(bytes) {
  let bin = "";
  for (let i = 0; i < bytes.length; i++) {
    bin += String.fromCharCode(bytes[i]);
  }
  return btoa(bin).replace(/\+/g, "-").replace(/\//g, "_").replace(/=+$/, "");
}

function constantTimeEqual(a, b) {
  if (typeof a !== "string" || typeof b !== "string" || a.length !== b.length) return false;
  let diff = 0;
  for (let i = 0; i < a.length; i++) {
    diff |= a.charCodeAt(i) ^ b.charCodeAt(i);
  }
  return diff === 0;
}

async function signProxyToken(endpoint, targetUrl, referer = "", originParam = "", exp = 0, env = null) {
  const key = await getHmacKey(env);
  const canonical = `${endpoint}\n${targetUrl}\n${referer || ""}\n${originParam || ""}\n${exp}`;
  const mac = await crypto.subtle.sign("HMAC", key, new TextEncoder().encode(canonical));
  return toBase64Url(new Uint8Array(mac));
}

async function buildSignedProxyUrl(workerOrigin, endpoint, targetUrl, referer = "", originParam = "", env = null, ttlSeconds = DEFAULT_PROXY_TTL_SECONDS) {
  if (!workerOrigin) return targetUrl;
  const exp = Math.floor(Date.now() / 1000) + ttlSeconds;
  const sig = await signProxyToken(endpoint, targetUrl, referer, originParam, exp, env);
  const originQs = originParam ? `&origin=${encodeURIComponent(originParam)}` : "";
  const refQs = referer ? `&referer=${encodeURIComponent(referer)}` : "";
  return `${workerOrigin}${endpoint}?url=${encodeURIComponent(targetUrl)}${refQs}${originQs}&exp=${exp}&sig=${sig}`;
}

async function verifyProxyToken(endpoint, targetUrl, referer, originParam, expStr, sig, env) {
  if (!targetUrl || isPrivateOrBlockedHost(targetUrl)) return false;
  if (!sig || !expStr || !/^\d+$/.test(expStr)) return false;
  const exp = Number(expStr);
  const now = Math.floor(Date.now() / 1000);
  // Reject expired or unreasonably far-future tokens (> 24h)
  if (!Number.isSafeInteger(exp) || exp < now || exp > now + 86400) {
    return false;
  }
  const expected = await signProxyToken(endpoint, targetUrl, referer, originParam, exp, env);
  return constantTimeEqual(sig, expected);
}

async function isAuthorizedProxyRequest(endpoint, targetUrl, referer, originParam, expStr, sig, env) {
  if (!targetUrl || isPrivateOrBlockedHost(targetUrl)) return { authorized: false, resolverSigned: false };
  const resolverSigned = await verifyProxyToken(endpoint, targetUrl, referer, originParam, expStr, sig, env);
  if (resolverSigned) {
    return { authorized: true, resolverSigned: true };
  }
  return { authorized: isAllowedTargetUrl(targetUrl), resolverSigned: false };
}

async function fetchWithManualRedirects(initialUrl, options = {}, timeoutMs = 8000, maxHops = 3, allowPublicHosts = false) {
  let curUrl = initialUrl;
  for (let hop = 0; hop <= maxHops; hop++) {
    if (isPrivateOrBlockedHost(curUrl)) {
      throw new Error(`Target URL ${curUrl} not allowed`);
    }
    if (!allowPublicHosts && !isAllowedTargetUrl(curUrl)) {
      throw new Error(`Target URL ${curUrl} not allowed`);
    }
    const res = await fetchWithTimeout(curUrl, { ...options, redirect: "manual" }, timeoutMs);
    if (res.status >= 301 && res.status <= 308) {
      const location = res.headers.get("Location");
      if (!location) return { response: res, finalUrl: curUrl };
      const resolved = new URL(location, curUrl).toString();
      if (isPrivateOrBlockedHost(resolved)) {
        throw new Error(`Redirect target ${resolved} not allowed`);
      }
      if (!allowPublicHosts && !isAllowedTargetUrl(resolved)) {
        throw new Error(`Redirect target ${resolved} not allowed`);
      }
      curUrl = resolved;
      continue;
    }
    return { response: res, finalUrl: curUrl };
  }
  throw new Error("Too many redirects");
}

function isAllowedTargetUrl(urlString) {
  try {
    const u = new URL(urlString);
    if (u.protocol !== "http:" && u.protocol !== "https:") return false;

    // 1. Strict blocking of private, loopback, link-local, cloud metadata IPs & hostnames
    if (isPrivateOrBlockedHost(urlString)) {
      return false;
    }

    const host = u.hostname.toLowerCase();

    // 2. Strict allowlist matching against authorized streaming hosts & CDNs
    const isDomainAllowed = ALLOWED_STREAM_DOMAINS.some(allowed =>
      host === allowed || host.endsWith("." + allowed)
    );

    return isDomainAllowed;
  } catch (_) {
    return false;
  }
}

// --- In-Memory Rate Limiting (Cloudflare Edge Free-Tier Protection) ---------
const ipRequestCounts = new Map();
const RATE_LIMIT_WINDOW_MS = 60 * 1000; // 1-minute sliding window
const MAX_REQUESTS_PER_MINUTE = 60;     // 60 requests/minute per client IP
const MAX_SIGNED_PROXY_REQUESTS_PER_MINUTE = 600; // Allow HLS segment buffering/seeking without 429

function isRateLimited(clientIp, bucket = "api", maxRequests = MAX_REQUESTS_PER_MINUTE) {
  if (!clientIp || clientIp === "127.0.0.1" || clientIp === "localhost") return false;
  const now = Date.now();
  const key = `${bucket}:${clientIp}`;
  let record = ipRequestCounts.get(key);
  if (!record || now - record.windowStart > RATE_LIMIT_WINDOW_MS) {
    ipRequestCounts.set(key, { count: 1, windowStart: now });
    // Keep map bounded to avoid worker memory leaks
    if (ipRequestCounts.size > 2000) {
      for (const [entryKey, rec] of ipRequestCounts.entries()) {
        if (now - rec.windowStart > RATE_LIMIT_WINDOW_MS) {
          ipRequestCounts.delete(entryKey);
        }
      }
    }
    return false;
  }
  record.count++;
  return record.count > maxRequests;
}

function getClientIp(request) {
  return request.headers.get("cf-connecting-ip") ||
         request.headers.get("x-forwarded-for")?.split(",")[0]?.trim() ||
         "unknown";
}

function rateLimitResponse() {
  return new Response(JSON.stringify({
    success: false,
    error: "Too many requests. Please slow down."
  }), {
    status: 429,
    headers: {
      ...corsHeaders(),
      "Content-Type": "application/json; charset=utf-8",
      "Retry-After": "60"
    }
  });
}

function isProxyRequestRateLimited(request, auth) {
  const clientIp = getClientIp(request);
  if (auth && auth.resolverSigned) {
    return isRateLimited(clientIp, "signed-proxy", MAX_SIGNED_PROXY_REQUESTS_PER_MINUTE);
  }
  return isRateLimited(clientIp, "api", MAX_REQUESTS_PER_MINUTE);
}

export default {
  async fetch(request, env, ctx) {
    const url = new URL(request.url);
    const path = url.pathname;

    // CORS preflight
    if (request.method === "OPTIONS") {
      return handleCors();
    }

    // Rate limiting check (signed proxy routes verify HMAC first and use higher segment bucket)
    const isProxyRoute = path === "/proxy/ts" || path === "/proxy/m3u8" || path === "/proxy/video";
    const hasProxySig = Boolean(url.searchParams.get("exp") && url.searchParams.get("sig"));
    if (!(isProxyRoute && hasProxySig)) {
      const clientIp = getClientIp(request);
      if (isRateLimited(clientIp)) {
        return rateLimitResponse();
      }
    }

    try {
      // 1. Health check
      if (path === "/" || path === "/health") {
        return jsonResponse({
          status: "online",
          service: "Animarvle Edge Relay",
          version: "2.2.0",
          colo: request.cf?.colo || "edge",
          proxySigningMode: (env && typeof env.PROXY_SECRET === "string" && env.PROXY_SECRET.length >= 16)
            ? "hmac-env-secret"
            : "ephemeral-allowlist-fallback",
          servers: ["Halo", "Nebula", "Prism (multi-audio)", "Solara", "Onyx", "Kitsune", "Velvet"],
          features: ["instant-playback", "206-range-streaming", "hls-adaptive", "multi-subtitle", "edge-cache", "ssrf-protected", "hmac-sha256", "rate-limited"]
        });
      }

      // Modular per-resolver route: /resolve/halo, /resolve/nebula, /resolve/prism, etc.
      if (path.startsWith("/resolve/")) {
        const resolverKey = path.replace("/resolve/", "").toLowerCase().trim();
        return await handleSingleResolver(request, url, ctx, env, resolverKey);
      }

      // 2. Stream Resolution API
      // GET /api/stream?title=...&year=...&type=movie|tv|anime&season=1&episode=1&tmdb=...
      if (path === "/api/stream" || path === "/resolve") {
        return await handleStreamResolve(request, url, ctx, env);
      }

            // 2b. Episode Metadata Resolution API (e.g. Adult Anime / Hentai episode lists with thumbnails)
      // GET /api/episodes?title=...&romaji=...&synonyms=...
      if (path === "/api/episodes") {
        return await handleEpisodes(request, url);
      }

      // 3. Search API
      // GET /api/search?q=...
      if (path === "/api/search") {
        return await handleSearch(request, url);
      }

      // 4. Video Stream & Partial Content Range Proxy (HTTP 206)
      // GET /proxy/video?url=<ENCODED_URL>
      if (path === "/proxy/video") {
        return await handleVideoProxy(request, url, env);
      }

      // 5. M3U8 Playlist Proxy & Header Rewriter
      // GET /proxy/m3u8?url=<ENCODED_URL>&referer=<REFERER>
      if (path === "/proxy/m3u8") {
        return await handleM3u8Proxy(request, url, env);
      }

      // 6. Video Segment / Chunk Proxy
      // GET /proxy/ts?url=<ENCODED_URL>&referer=<REFERER>
      if (path === "/proxy/ts") {
        return await handleSegmentProxy(request, url, env);
      }

      return jsonResponse({ error: "Endpoint not found" }, 404);
    } catch (err) {
      return jsonResponse({
        success: false,
        error: err.message || "Internal server error"
      }, 500);
    }
  }
};

async function handleSingleResolver(request, url, ctx, env, resolverKey) {
  const title = url.searchParams.get("title") || "";
  const year = url.searchParams.get("year") || "";
  const type = (url.searchParams.get("type") || "movie").toLowerCase();
  const season = url.searchParams.get("season") || "1";
  const episode = url.searchParams.get("episode") || "1";
  const tmdbId = url.searchParams.get("tmdb") || "";
  const imdbId = url.searchParams.get("imdb") || "";
  const origLang = url.searchParams.get("orig_lang") || url.searchParams.get("original_language") || "";

  let resolvedTmdb = tmdbId;
  let resolvedImdb = imdbId;
  let resolvedTitle = title;
  let resolvedOrigLang = origLang;

  if (!resolvedTmdb && title) {
    const meta = await lookupMediaMetadata(title, type, year, env);
    if (meta) {
      resolvedTmdb = meta.tmdbId || "";
      resolvedImdb = meta.imdbId || "";
      resolvedTitle = meta.title || title;
      if (!resolvedOrigLang) resolvedOrigLang = meta.originalLanguage || "";
    }
  }

  let streams = [];
  switch (resolverKey) {
    case "halo":
    case "nebula": {
      if (resolvedTmdb) {
        const res = await resolveVidLink(type, resolvedTmdb, season, episode, url.origin, resolvedOrigLang, env);
        streams = res.filter(s => s.serverKey === resolverKey);
      }
      break;
    }
    case "prism": {
      if (resolvedTmdb || resolvedImdb) {
        const res = await resolvePrismMultiAudio(resolvedTmdb, resolvedImdb, type, season, episode, resolvedOrigLang, url.origin, env);
        if (res) streams = [res];
      }
      break;
    }
    case "solara": {
      if (resolvedTmdb || resolvedImdb) {
        const reqLang = (url.searchParams.get("lang") || url.searchParams.get("audio") || "").toLowerCase();
        streams = await resolveFallbackHls(resolvedTmdb, resolvedImdb, type, season, episode, url.origin, resolvedOrigLang, env, reqLang);
      }
      break;
    }
    case "kitsune": {
      streams = await resolveAnimeHls(resolvedTitle || title, season, episode, url.origin, url.searchParams.get("lang") || "", env);
      break;
    }
    case "onyx": {
      const res = await resolveAniKotoMegaPlay(resolvedTitle || title, season, episode, url.origin, url.searchParams.get("lang") || "", env);
      if (res) streams = Array.isArray(res) ? res : [res];
      break;
    }
    case "velvet": {
      const res = await resolveKissKH(resolvedTitle || title, type, season, episode, url.origin, env);
      if (res) streams = Array.isArray(res) ? res : [res];
      break;
    }
    default: {
      return jsonResponse({ success: false, error: `Unknown resolver: ${resolverKey}` }, 400);
    }
  }

  return jsonResponse({
    success: streams.length > 0,
    resolver: resolverKey,
    streams: streams
  }, streams.length > 0 ? 200 : 404);
}

// --- Stream Resolvers -------------------------------------------------------

async function handleStreamResolve(request, url, ctx, env) {
  const title = url.searchParams.get("title") || "";
  const romaji = url.searchParams.get("romaji") || "";
  const synonyms = (url.searchParams.get("synonyms") || "").split("|").map(s => s.trim()).filter(Boolean);
  const year = url.searchParams.get("year") || "";
  const type = (url.searchParams.get("type") || "movie").toLowerCase();
  const season = url.searchParams.get("season") || "1";
  const episode = url.searchParams.get("episode") || "1";
  const tmdbId = url.searchParams.get("tmdb") || "";
  const imdbId = url.searchParams.get("imdb") || "";

  if (!title && !tmdbId && !imdbId) {
    return jsonResponse({ success: false, error: "Missing title, tmdb, or imdb parameter" }, 400);
  }

  // Edge cache lookup (30-minute TTL, bypassable with nocache=1 or refresh=1)
  const nocache = url.searchParams.get("nocache") === "1" || url.searchParams.get("refresh") === "1";
  const cacheKey = new Request(url.toString(), request);
  const cache = typeof caches !== "undefined" ? caches.default : null;
  if (cache && !nocache) {
    const cachedResponse = await cache.match(cacheKey);
    if (cachedResponse) {
      const res = new Response(cachedResponse.body, cachedResponse);
      res.headers.set("X-Cache-Status", "HIT");
      return res;
    }
  }

  const isHentai = type === "hentai" || type === "adult" || url.searchParams.get("adult") === "1";

  // 1. Resolve TMDB ID if not directly provided (NEVER lookup TMDB for adult/hentai content)
  let resolvedTmdb = isHentai ? "" : tmdbId;
  let resolvedImdb = isHentai ? "" : imdbId;
  let resolvedTitle = title;
  let resolvedYear = year;
  let resolvedOrigLang = url.searchParams.get("orig_lang") || url.searchParams.get("original_language") || "";
  let isAnimation = false;

  if (!isHentai && !resolvedTmdb && title) {
    const cleanLookupTitle = title.replace(/\s*(\(dub\)|\(sub\)|\(raw\)|\[dub\]|\[sub\]|\[raw\])\s*$/gi, "").trim();
    const meta = await lookupMediaMetadata(cleanLookupTitle, type, year, env);
    if (meta) {
      resolvedTmdb = meta.tmdbId || "";
      resolvedImdb = meta.imdbId || "";
      resolvedTitle = meta.title || title;
      resolvedYear = meta.year || year;
      if (!resolvedOrigLang && meta.originalLanguage) {
        resolvedOrigLang = meta.originalLanguage;
      }
      if (meta.genreIds && meta.genreIds.includes(16)) {
        isAnimation = true;
      }
    }
  }

  if (!isHentai && resolvedTmdb) {
    const details = await getTmdbMediaDetails(resolvedTmdb, type, env);
    if (details) {
      if (!resolvedOrigLang && details.originalLanguage) {
        resolvedOrigLang = details.originalLanguage;
      }
      if (details.isAnimation) {
        isAnimation = true;
      }
    }
  }

  if (!resolvedOrigLang && type === "anime") {
    resolvedOrigLang = "ja";
  }

  const reqLang = (url.searchParams.get("lang") || url.searchParams.get("audio") || "").toLowerCase();
  const streams = [];
  const fetchPromises = [];

  // Mainstream Anime Content: strictly non-hentai animation or anime
  const isAnimeContent = !isHentai && (
    type === "anime" ||
    (isAnimation && (resolvedOrigLang === "ja" || Boolean(romaji))) ||
    Boolean(romaji && resolvedOrigLang === "ja")
  );

  // Provider A: VidLink Pro High-Speed CDN Streams (STRICTLY for Movies & TV series)
  // NEVER query VidLink for Anime or Hentai: upstream VidLink serves poisoned troll loops (Morbius, adult JAV)
  if (resolvedTmdb && !isAnimeContent && !isHentai) {
    fetchPromises.push(
      resolveVidLink(type, resolvedTmdb, season, episode, url.origin, resolvedOrigLang, env)
        .then(res => { if (res) streams.push(...res); })
        .catch(() => {})
    );
    // Provider A2: Prism (MultiEmbed + Videasy Multi-Audio) & Solara (2Embed) for Movies & TV
    if (type === "movie" || type === "tv" || type === "series") {
      fetchPromises.push(
        resolvePrismMultiAudio(resolvedTmdb, resolvedImdb, type, season, episode, resolvedOrigLang, url.origin, env)
          .then(res => { if (res) streams.push(res); })
          .catch(() => {})
      );
      fetchPromises.push(
        resolveFallbackHls(resolvedTmdb, resolvedImdb, type, season, episode, url.origin, resolvedOrigLang, env, reqLang)
          .then(res => { if (res) streams.push(...res); })
          .catch(() => {})
      );
      // Provider A3: KissKH (Velvet) Asian Drama / Cinema & International Movies/TV
      fetchPromises.push(
        resolveKissKH(resolvedTitle || title, type, season, episode, url.origin, env)
          .then(res => { if (res) streams.push(res); })
          .catch(() => {})
      );
    }
  }

  // Provider B: Anime Native HLS (STRICTLY for Mainstream Anime, NEVER for Hentai)
  if (isAnimeContent && !isHentai) {
    // Onyx (AniKoto / MegaPlay) - PRIMARY DEFAULT ANIME SERVER
    fetchPromises.push(
      resolveAniKotoMegaPlay(resolvedTitle || title, season, episode, url.origin, reqLang, env)
        .then(res => { if (res) { if (Array.isArray(res)) streams.push(...res); else streams.push(res); } })
        .catch(() => {})
    );
    // Kitsune (Miru Animex + Gogoanime/Anitaku fallback) - SECONDARY ANIME SERVER
    fetchPromises.push(
      resolveAnimeHls(resolvedTitle || title, season, episode, url.origin, reqLang, env)
        .then(res => { if (res) streams.push(...res); })
        .catch(() => {})
    );
    // Velvet (KissKH) - TERTIARY ANIME FALLBACK
    fetchPromises.push(
      resolveKissKH(resolvedTitle || title, "anime", season, episode, url.origin, env)
        .then(res => { if (res) streams.push(res); })
        .catch(() => {})
    );
    if (!reqLang || reqLang === "pt" || reqLang === "es" || reqLang === "ja") {
      fetchPromises.push(
        resolveAnimaHD(resolvedTitle || title, episode, url.origin, env)
          .then(res => { if (res) streams.push(...res); })
          .catch(() => {})
      );
    }
  }

  // Provider F: Hindi Dubbed / Bollywood / Dual Audio (MoviesMod)
  if (!isHentai && (!reqLang || reqLang === "hi" || reqLang === "hindi")) {
    fetchPromises.push(
      resolveHindiStreams(resolvedTitle || title, resolvedYear || year, type, season, episode, url.origin, env)
        .then(res => { if (res) streams.push(...res); })
        .catch(() => {})
    );
  }

  // Provider G: Spanish (PelisPlusHD) - gated when Spanish requested
  if (!isHentai && (reqLang === "es" || reqLang === "spanish" || reqLang === "spa")) {
    fetchPromises.push(
      resolveSpanishStreams(resolvedTitle || title, type, resolvedTmdb, season, episode, url.origin)
        .then(res => { if (res) streams.push(...res); })
        .catch(() => {})
    );
  }

  // Provider H: Arabic (EgyDead) - gated when Arabic requested
  if (!isHentai && (reqLang === "ar" || reqLang === "arabic")) {
    fetchPromises.push(
      resolveArabicStreams(resolvedTitle || title, type, season, episode, url.origin)
        .then(res => { if (res) streams.push(...res); })
        .catch(() => {})
    );
  }

  // Provider I: Chinese Donghua (DonghuaStream)
  if (!isHentai && (type === "anime" || (title && title.toLowerCase().includes("donghua"))) && (!reqLang || reqLang === "zh" || reqLang === "chinese")) {
    fetchPromises.push(
      resolveDonghuaStreams(resolvedTitle || title, episode, url.origin, env)
        .then(res => { if (res) streams.push(...res); })
        .catch(() => {})
    );
  }

  // Provider J: Adult Anime Streams (HentaiNi, HentaiMama, AnimeSex)
  // Strictly isolated to adult/hentai content; NEVER execute for mainstream anime or movies
  if (isHentai) {
    fetchPromises.push(
      resolveAdultAnimeStreams(title || resolvedTitle, episode, url.origin, romaji, synonyms, env)
        .then(res => { if (res) streams.push(...res); })
        .catch(() => {})
    );
  }

  await Promise.allSettled(fetchPromises);

  // Sort streams: for mainstream anime, prioritize Onyx as the primary server, followed by Kitsune and Velvet;
  // if reqLang was requested, prioritize streams matching that language
  if (!isHentai && (type === "anime" || isAnimeContent)) {
    streams.sort((a, b) => {
      if (reqLang) {
        const aMatch = (a.audioLanguage?.toLowerCase() === reqLang || a.languageCode === reqLang) ? 1 : 0;
        const bMatch = (b.audioLanguage?.toLowerCase() === reqLang || b.languageCode === reqLang) ? 1 : 0;
        if (aMatch !== bMatch) return bMatch - aMatch;
      }
      const aOnyx = (a.serverKey === "onyx" || (a.server && a.server.toLowerCase() === "onyx")) ? 1 : 0;
      const bOnyx = (b.serverKey === "onyx" || (b.server && b.server.toLowerCase() === "onyx")) ? 1 : 0;
      if (aOnyx !== bOnyx) return bOnyx - aOnyx;

      const aKitsune = (a.serverKey === "kitsune" || (a.server && a.server.toLowerCase() === "kitsune")) ? 1 : 0;
      const bKitsune = (b.serverKey === "kitsune" || (b.server && b.server.toLowerCase() === "kitsune")) ? 1 : 0;
      if (aKitsune !== bKitsune) return bKitsune - aKitsune;

      const aVelvet = (a.serverKey === "velvet" || (a.server && a.server.toLowerCase() === "velvet")) ? 1 : 0;
      const bVelvet = (b.serverKey === "velvet" || (b.server && b.server.toLowerCase() === "velvet")) ? 1 : 0;
      if (aVelvet !== bVelvet) return bVelvet - aVelvet;

      return 0;
    });
  } else {
    const movieServerRank = s => {
      const k = (s.serverKey || s.server || "").toLowerCase();
      if (k === "halo") return 3;
      if (k === "prism") return 2;
      if (k === "solara") return 1;
      return 0;
    };
    const preferredLang = (reqLang || resolvedOrigLang || "").toLowerCase();
    streams.sort((a, b) => {
      if (preferredLang) {
        const aMatch = (a.audioLanguage?.toLowerCase() === preferredLang || a.languageCode?.toLowerCase() === preferredLang) ? 1 : 0;
        const bMatch = (b.audioLanguage?.toLowerCase() === preferredLang || b.languageCode?.toLowerCase() === preferredLang) ? 1 : 0;
        if (aMatch !== bMatch) return bMatch - aMatch;
      }
      return movieServerRank(b) - movieServerRank(a);
    });
  }

  // Group streams into 1-to-1 Branded Server model (Halo, Nebula, Prism, Solara, Kitsune, Velvet, etc.)
  // Include languageCode alongside audio so multi-language DUB tracks (English, Hindi, Tamil, etc.) are preserved.
  const finalServers = [];
  const seenServers = new Set();

  for (const s of streams) {
    if (!s || !s.url) continue;
    const serverKey = (s.serverKey || s.server || "").toLowerCase().trim();
    const audioKey = (s.audio || "").toLowerCase().trim();
    const langKey = (s.languageCode || "").toLowerCase().trim();
    const key = `${serverKey}:${audioKey}:${langKey}`;
    if (!serverKey || seenServers.has(key)) continue;
    seenServers.add(key);

    const langMeta = getLanguageMeta(s.languageCode || s.audioLanguage || resolvedOrigLang || "en");
    finalServers.push({
      serverKey: s.serverKey || key,
      server: s.server,
      url: s.url,
      rawUrl: s.rawUrl || s.url,
      kind: s.kind || "hls",
      quality: s.quality || "1080p",
      qualities: s.qualities || { [s.quality || "1080p"]: s.url },
      audio: s.audio || (langMeta.code === "ja" || langMeta.code === "zh" ? "SUB" : "DUB"),
      audioLanguage: s.audioLanguage || langMeta.name,
      languageCode: s.languageCode || langMeta.code,
      flag: s.flag || (s.isMultiAudio ? "\ud83c\udf10" : langMeta.flag),
      isMultiAudio: !!s.isMultiAudio,
      audioTracks: s.audioTracks || [],
      headers: s.headers || {},
      subtitles: s.subtitles || []
    });
  }

  const availableLanguages = Array.from(new Set(finalServers.map(s => s.audioLanguage).filter(Boolean)));

  const responseBody = {
    success: finalServers.length > 0,
    title: resolvedTitle || title,
    type: type,
    season: parseInt(season, 10),
    episode: parseInt(episode, 10),
    availableLanguages: availableLanguages,
    count: finalServers.length,
    streams: finalServers
  };

  const status = finalServers.length > 0 ? 200 : 404;
  const response = jsonResponse(responseBody, status);
  response.headers.set("Cache-Control", "public, max-age=1800, s-maxage=1800"); // 30 minutes (CDN links have 1-hour signed TTL)
  response.headers.set("X-Cache-Status", "MISS");

  // Save to edge cache in background
  if (finalServers.length > 0 && cache && ctx && ctx.waitUntil) {
    ctx.waitUntil(cache.put(cacheKey, response.clone()));
  }

  return response;
}

// --- VidLink Native Encrypted Resolver (Halo & Nebula) ----------------------

function encryptVidLinkToken(mediaId) {
  const timestamp = Math.floor(Date.now() / 1000) + 480;
  
  // Pack 64-bit BigEndian uint timestamp
  const tsBuf = new Uint8Array(8);
  const view = new DataView(tsBuf.buffer);
  view.setBigUint64(0, BigInt(timestamp), false); // BigEndian
  
  const idBuf = new TextEncoder().encode(String(mediaId));
  const message = new Uint8Array(idBuf.length + 8);
  message.set(idBuf, 0);
  message.set(tsBuf, idBuf.length);
  
  const encrypted = nacl.secretbox(message, VIDLINK_NONCE, VIDLINK_KEY);
  
  const fullPayload = new Uint8Array(24 + encrypted.length);
  fullPayload.set(VIDLINK_NONCE, 0);
  fullPayload.set(encrypted, 24);
  
  return bytesToBase64Url(fullPayload);
}

async function resolveVidLink(type, tmdbId, season, episode, workerOrigin, mediaOriginalLanguage = "", env = null) {
  try {
    const token = encryptVidLinkToken(tmdbId);
    const isTv = type === "tv" || type === "series" || type === "anime";
    const baseEndpoint = isTv
      ? `https://vidlink.pro/api/b/tv/${token}/${season}/${episode}`
      : `https://vidlink.pro/api/b/movie/${token}`;
    const vidlinkHeaders = {
      "User-Agent": "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 Chrome/137.0.0.0 Safari/537.36",
      "Origin": "https://vidlink.pro",
      "Referer": "https://vidlink.pro/"
    };

    // Uncached VidLink lookups can take 5-6s; retry once without multiLang on timeout/5xx
    let res = null;
    /** @type {Array<[string, number]>} */
    const attempts = [["?multiLang=1", 7500], ["", 4500]];
    for (const [suffix, ms] of attempts) {
      try {
        const attempt = await fetchWithTimeout(`${baseEndpoint}${suffix}`, { headers: vidlinkHeaders }, ms);
        if (attempt.ok) {
          res = attempt;
          break;
        }
        if (attempt.status < 500 && attempt.status !== 429) {
          return [];
        }
      } catch (_) {}
    }

    if (!res || !res.ok) return [];

    const data = await res.json();
    if (!data || !data.stream) return [];
    const quals = data.stream?.qualities || {};
    const captions = (data.stream?.captions || []).map(c => ({
      label: c.language || "Subtitle",
      language: c.language || "en",
      url: c.url,
      type: c.type || "srt"
    }));

    function normalizeQualityLabel(rawKey) {
      const k = String(rawKey || "").trim();
      return /^\d+$/.test(k) ? `${k}p` : k;
    }

    // Normalize bcdn4 to primary operational bcdn to avoid 403 Forbidden
    function cleanCdnUrl(u) {
      if (!u) return u;
      return u.replace(/bcdn\d*\.hakunaymatata\.com/gi, "bcdn.hakunaymatata.com");
    }

    // Reject poisoned HTML/scraper placeholder URLs (e.g. fzmovies.cms, fzmovies.net, ailok.pe/info)
    function isPlayableMediaUrl(rawUrl) {
      if (typeof rawUrl !== "string") return false;
      const trimmed = rawUrl.trim();
      if (!trimmed || /\s/.test(trimmed)) return false;
      let parsed;
      try {
        parsed = new URL(trimmed);
      } catch (_) {
        return false;
      }
      if (parsed.protocol !== "https:" && parsed.protocol !== "http:") return false;
      const host = parsed.hostname.toLowerCase();
      if (host.includes("fzmovies.") || host.includes("ailok.")) return false;
      const pathLower = parsed.pathname.toLowerCase();
      if (!pathLower.startsWith("/proxy/")) {
        if (/\.(html?|php|aspx?)(\/|$)/i.test(pathLower) || pathLower.startsWith("/info/")) {
          return false;
        }
      }
      return true;
    }

    const cleanedQualities = {};
    for (const [qKey, qVal] of Object.entries(quals)) {
      if (qVal && qVal.url) {
        const cleaned = cleanCdnUrl(qVal.url);
        if (!isPlayableMediaUrl(cleaned)) continue;
        const label = normalizeQualityLabel(qKey);
        cleanedQualities[label] = cleaned;
      }
    }

    const isAnime = type === "anime";
    const defaultLang = isAnime ? "ja" : "en";
    const langMeta = getLanguageMeta(mediaOriginalLanguage || defaultLang);

    function getStreamHeaders(streamUrl, specificHeaders = {}) {
      const isFilmboom = streamUrl && (streamUrl.includes("filmboom") || streamUrl.includes("bcdnxw."));
      const isBcdn = streamUrl && (streamUrl.includes("hakunaymatata.com") || streamUrl.includes("bcdn.") || streamUrl.includes("acdn.") || streamUrl.includes("vcdn.") || streamUrl.includes("fcdn.") || streamUrl.includes("watch32."));

      if (isBcdn && !isFilmboom) {
        // bcdn.hakunaymatata.com strictly returns HTTP 429 when given filmboom referer or origin!
        return {
          "User-Agent": "okhttp/4.12.0",
          "Accept": "*/*"
        };
      }
      if (isFilmboom) {
        return {
          "User-Agent": "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/137.0.0.0 Safari/537.36",
          "Referer": "https://filmboom.top/",
          "Origin": "https://filmboom.top",
          "Accept": "*/*"
        };
      }
      const h = { "User-Agent": "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/137.0.0.0 Safari/537.36" };
      if (specificHeaders && typeof specificHeaders === "object") {
        for (const [k, v] of Object.entries(specificHeaders)) {
          if (v) {
            const normalizedKey = k.toLowerCase() === "user-agent" ? "User-Agent" :
                                 k.toLowerCase() === "referer" ? "Referer" :
                                 k.toLowerCase() === "origin" ? "Origin" :
                                 k.charAt(0).toUpperCase() + k.slice(1).toLowerCase();
            h[normalizedKey] = v;
          }
        }
      }
      if (!h["Referer"] && !h["referer"]) {
        h["Origin"] = "https://vidlink.pro";
      }
      return h;
    }

    const qualityOrder = ["1080", "1080p", "720", "720p", "2160", "2160p", "1440", "1440p", "480", "480p", "360", "360p", "240", "240p"];
    let bestKey = qualityOrder.find(k => quals[k] && quals[k].url && isPlayableMediaUrl(cleanCdnUrl(quals[k].url)));
    if (!bestKey) {
      bestKey = Object.keys(quals).find(k => quals[k] && quals[k].url && isPlayableMediaUrl(cleanCdnUrl(quals[k].url)));
    }

    const results = [];
    if (bestKey) {
      const chosen = quals[bestKey];
      const cleanedUrl = cleanCdnUrl(chosen.url);
      results.push({
        serverKey: "halo",
        server: "Halo",
        url: cleanedUrl,
        rawUrl: cleanedUrl,
        kind: "mp4",
        quality: normalizeQualityLabel(bestKey),
        qualities: cleanedQualities,
        audio: langMeta.code === "ja" ? "SUB" : "DUB",
        audioLanguage: langMeta.name,
        languageCode: langMeta.code,
        flag: langMeta.flag,
        isMultiAudio: false,
        headers: getStreamHeaders(cleanedUrl, chosen.headers),
        subtitles: captions
      });
      return results;
    }

    // Fallback when VidLink returns an HLS playlist instead of discrete MP4 qualities
    const playlistUrl = typeof data.stream?.playlist === "string" ? data.stream.playlist.trim() : "";
    if (isPlayableMediaUrl(playlistUrl)) {
      const proxyUrl = workerOrigin
        ? await buildSignedProxyUrl(workerOrigin, "/proxy/m3u8", playlistUrl, "https://vidlink.pro/", "", env)
        : playlistUrl;
      results.push({
        serverKey: "halo",
        server: "Halo",
        url: proxyUrl,
        rawUrl: playlistUrl,
        kind: "hls",
        quality: "1080p",
        qualities: { "1080p": proxyUrl },
        audio: langMeta.code === "ja" ? "SUB" : "DUB",
        audioLanguage: langMeta.name,
        languageCode: langMeta.code,
        flag: langMeta.flag,
        isMultiAudio: false,
        headers: getStreamHeaders(playlistUrl),
        subtitles: captions
      });
    }

    return results;
  } catch (_) {
    return [];
  }
}

// --- Miru AniGoGo Port (Animex.one GraphQL + REST Resolver) ------------------

async function resolveMiruAnimex(title, season = "1", episode = "1", workerOrigin = "", reqLang = "", env = null) {
  const results = [];
  if (!title) return results;

  const cleanTitle = title.replace(/\s*(\(dub\)|\(sub\)|\(raw\)|\[dub\]|\[sub\]|\[raw\])\s*$/gi, "").trim();
  const seasonNum = parseInt(season, 10) || 1;
  const searchTerm = seasonNum > 1 && !/season\s*\d+/i.test(cleanTitle)
    ? `${cleanTitle} Season ${seasonNum}`
    : cleanTitle;

  const animexHeaders = buildChrome133Headers("https://animex.one/", "https://animex.one", {
    "Content-Type": "application/json",
    "Sec-Fetch-Site": "same-site"
  });

  try {
    const query = `
      query FastSearch($query: String, $limit: Int) {
        catalogAnime(filter: { query: $query }, limit: $limit) {
          items {
            id
            anilistId
            titleEnglish
            titleRomaji
          }
        }
      }
    `;
    const searchRes = await fetchWithTimeout("https://graphql.animex.one/graphql", {
      method: "POST",
      headers: animexHeaders,
      body: JSON.stringify({ query, variables: { query: searchTerm, limit: 10 } })
    }, 3000);

    if (!searchRes.ok) return results;
    const searchData = await searchRes.json().catch(() => null);
    let items = searchData?.data?.catalogAnime?.items || [];

    // Fallback search without "Season X" suffix if empty
    if (!items.length && searchTerm !== cleanTitle) {
      const fbRes = await fetchWithTimeout("https://graphql.animex.one/graphql", {
        method: "POST",
        headers: animexHeaders,
        body: JSON.stringify({ query, variables: { query: cleanTitle, limit: 10 } })
      }, 2500);
      if (fbRes.ok) {
        const fbData = await fbRes.json().catch(() => null);
        items = fbData?.data?.catalogAnime?.items || [];
      }
    }
    if (!items.length) return results;

    const matched = items.find(it =>
      (it.titleEnglish && isConfidentMatch(searchTerm, it.titleEnglish)) ||
      (it.titleRomaji && isConfidentMatch(searchTerm, it.titleRomaji)) ||
      (it.titleEnglish && isConfidentMatch(cleanTitle, it.titleEnglish)) ||
      (it.titleRomaji && isConfidentMatch(cleanTitle, it.titleRomaji))
    );
    if (!matched || !matched.id) return results;

    const animeId = matched.id;
    const epNum = String(parseInt(episode, 10) || 1);

    const srvRes = await fetchWithTimeout(
      `https://pp.animex.one/rest/api/servers?id=${encodeURIComponent(animeId)}&epNum=${encodeURIComponent(epNum)}`,
      { headers: animexHeaders },
      2500
    );
    const srvData = srvRes.ok ? await srvRes.json().catch(() => null) : null;

    const pickProviders = (list, fallback) => {
      if (!Array.isArray(list) || !list.length) return [fallback];
      const def = list.find(p => p.default)?.id;
      const others = list.map(p => p.id).filter(id => id && id !== def);
      return def ? [def, ...others.slice(0, 1)] : others.slice(0, 2);
    };

    const subProviders = pickProviders(srvData?.subProviders, "nero");
    const dubProviders = Array.isArray(srvData?.dubProviders) && srvData.dubProviders.length
      ? pickProviders(srvData.dubProviders, "nero")
      : [];

    const fetchSourceForType = async (audioType, providers) => {
      for (const provId of providers) {
        try {
          const srcRes = await fetchWithTimeout(
            `https://pp.animex.one/rest/api/sources?id=${encodeURIComponent(animeId)}&epNum=${encodeURIComponent(epNum)}&type=${audioType}&providerId=${encodeURIComponent(provId)}`,
            { headers: animexHeaders },
            3000
          );
          if (!srcRes.ok) continue;
          const srcData = await srcRes.json().catch(() => null);
          const firstSource = srcData?.sources?.find(s => s && s.url);
          if (!firstSource) continue;

          const rawUrl = firstSource.url;
          const ref = srcData?.headers?.Referer || "https://animex.one/";
          const proxyUrl = await buildSignedProxyUrl(workerOrigin, "/proxy/m3u8", rawUrl, ref, "", env);

          const subtitles = (srcData?.tracks || [])
            .filter(t => t && t.url && t.kind !== "thumbnails" && !/thumbnails\.vtt|\/preview\//i.test(t.url) && !/^thumbnails?$/i.test((t.label || "").trim()))
            .map(t => ({
              language: (t.lang || "en").toLowerCase(),
              title: t.label || t.lang || "Subtitle",
              url: t.url
            }));

          const introChap = (srcData?.chapters || []).find(c => /intro/i.test(c.title || ""));
          const outroChap = (srcData?.chapters || []).find(c => /outro/i.test(c.title || ""));

          const isDub = audioType === "dub";
          return {
            serverKey: "kitsune",
            server: "Kitsune",
            url: proxyUrl,
            rawUrl,
            kind: "hls",
            quality: firstSource.quality || "auto",
            audio: isDub ? "DUB" : "SUB",
            audioLanguage: isDub ? "English" : "Japanese",
            languageCode: isDub ? "en" : "ja",
            flag: isDub ? "\ud83c\uddfa\ud83c\uddf8" : "\ud83c\uddef\ud83c\uddf5",
            headers: { "Referer": ref },
            subtitles,
            skipIntro: introChap ? { start: introChap.start, end: introChap.end } : null,
            skipOutro: outroChap ? { start: outroChap.start, end: outroChap.end } : null
          };
        } catch (_) {}
      }
      return null;
    };

    const wantsDub = reqLang === "en" || reqLang === "dub" || reqLang === "english";
    const wantsSub = reqLang === "ja" || reqLang === "sub" || reqLang === "japanese";

    const tasks = [];
    if (!wantsDub) tasks.push(fetchSourceForType("sub", subProviders));
    if (!wantsSub && dubProviders.length) tasks.push(fetchSourceForType("dub", dubProviders));

    const resolved = (await Promise.all(tasks)).filter(Boolean);
    results.push(...resolved);
  } catch (_) {}

  return results;
}

// --- Anime HLS Resolver (Kitsune: Miru Animex + Consumet GogoAnime Fallback) -

async function resolveAnimeHls(title, season, episode, workerOrigin, reqLang = "", env = null) {
  const miruResults = await resolveMiruAnimex(title, season, episode, workerOrigin, reqLang, env);
  if (miruResults.length > 0) return miruResults;

  const results = [];
  if (!title) return results;

  try {
    const cleanTitle = encodeURIComponent(title.replace(/[^\w\s]/gi, "").trim());
    const consumetUrl = `https://api-consumet-org-production.up.railway.app/anime/gogoanime/${cleanTitle}`;

    const res = await fetchWithTimeout(consumetUrl, {}, 1500);

    if (res.ok) {
      const searchData = await res.json();
      const firstShow = searchData?.results?.[0];
      if (firstShow && firstShow.id) {
        const subPromise = (async () => {
          try {
            const subEpId = `${firstShow.id}-episode-${episode}`;
            const subWatchUrl = `https://api-consumet-org-production.up.railway.app/anime/gogoanime/watch/${subEpId}`;
            const subRes = await fetchWithTimeout(subWatchUrl, {}, 3000);
            if (subRes.ok) {
              const epData = await subRes.json();
              for (const s of epData?.sources || []) {
                if (s.url && s.url.includes(".m3u8")) {
                  const proxyUrl = await buildSignedProxyUrl(workerOrigin, "/proxy/m3u8", s.url, "https://anitaku.to/", "", env);
                  results.push({
                    serverKey: "kitsune",
                    server: "Kitsune",
                    url: proxyUrl,
                    rawUrl: s.url,
                    kind: "hls",
                    quality: s.quality || "auto",
                    audio: "SUB",
                    audioLanguage: "Japanese",
                    languageCode: "ja",
                    flag: "\ud83c\uddef\ud83c\uddf5",
                    headers: { "Referer": "https://anitaku.to/" }
                  });
                  break;
                }
              }
            }
          } catch (_) {}
        })();

        const dubPromise = (async () => {
          try {
            const dubEpId = `${firstShow.id}-dub-episode-${episode}`;
            const dubWatchUrl = `https://api-consumet-org-production.up.railway.app/anime/gogoanime/watch/${dubEpId}`;
            const dubRes = await fetchWithTimeout(dubWatchUrl, {}, 3000);
            if (dubRes.ok) {
              const dubData = await dubRes.json();
              for (const s of dubData?.sources || []) {
                if (s.url && s.url.includes(".m3u8")) {
                  const proxyUrl = await buildSignedProxyUrl(workerOrigin, "/proxy/m3u8", s.url, "https://anitaku.to/", "", env);
                  results.push({
                    serverKey: "kitsune",
                    server: "Kitsune",
                    url: proxyUrl,
                    rawUrl: s.url,
                    kind: "hls",
                    quality: s.quality || "auto",
                    audio: "DUB",
                    audioLanguage: "English",
                    languageCode: "en",
                    flag: "\ud83c\uddfa\ud83c\uddf8",
                    headers: { "Referer": "https://anitaku.to/" }
                  });
                  break;
                }
              }
            }
          } catch (_) {}
        })();

        await Promise.allSettled([subPromise, dubPromise]);
      }
    }
  } catch (_) {}

  return results;
}

// --- AniKoto & MegaPlay Native Encrypted Resolver (Onyx) -------------------

async function decryptMegaPlay(encStr) {
  try {
    let base64 = encStr.replace(/-/g, "+").replace(/_/g, "/");
    while (base64.length % 4 !== 0) base64 += "=";
    const binaryString = atob(base64);
    const cipherBytes = new Uint8Array(binaryString.length);
    for (let i = 0; i < binaryString.length; i++) {
      cipherBytes[i] = binaryString.charCodeAt(i);
    }

    const keyBytes = new Uint8Array(32);
    const rawKeyStr = "i?LMTAx0Q6,:}50U";
    for (let i = 0; i < rawKeyStr.length; i++) {
      keyBytes[i] = rawKeyStr.charCodeAt(i);
    }

    const ivStr = "W0;27ToaUpl_P%'c";
    const ivBytes = new Uint8Array(16);
    for (let i = 0; i < ivStr.length; i++) {
      ivBytes[i] = ivStr.charCodeAt(i);
    }

    const cryptoKey = await crypto.subtle.importKey(
      "raw",
      keyBytes,
      { name: "AES-CBC" },
      false,
      ["decrypt"]
    );

    const decryptedBuf = await crypto.subtle.decrypt(
      { name: "AES-CBC", iv: ivBytes },
      cryptoKey,
      cipherBytes
    );

    return JSON.parse(new TextDecoder().decode(decryptedBuf));
  } catch (err) {
    return null;
  }
}

async function resolveAniKotoMegaPlay(title, season = "1", episode = "1", workerOrigin = "", reqLang = "", env = null) {
  if (!title) return null;
  const cleanTitle = title.replace(/\s*(\(dub\)|\(sub\)|\(raw\)|\[dub\]|\[sub\]|\[raw\])\s*$/gi, "").trim();
  const domains = ["https://anikoto.net", "https://anikoto.me", "https://anikototv.to"];
  
  for (const base of domains) {
    try {
      const searchUrl = `${base}/ajax/anime/search?keyword=${encodeURIComponent(cleanTitle)}`;
      const searchRes = await fetchWithTimeout(searchUrl, {
        headers: {
          "User-Agent": "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36",
          "X-Requested-With": "XMLHttpRequest",
          "Referer": `${base}/`
        }
      }, 3500);
      if (!searchRes.ok) continue;
      const searchData = await searchRes.json().catch(() => null);
      if (!searchData) continue;
      const searchHtml = searchData.result?.html || searchData.html || "";
      if (!searchHtml) continue;

      const itemRegex = /<a class="item" href="([^"]+)">[\s\S]*?<div class="name d-title"(?: data-jp="([^"]*)")?>([^<]+)<\/div>/gi;
      let itemMatch;
      const items = [];
      while ((itemMatch = itemRegex.exec(searchHtml)) !== null) {
        items.push({ href: itemMatch[1], jp: itemMatch[2] || "", title: itemMatch[3].trim() });
      }
      if (!items.length) continue;

      const matched = items.find(it => isConfidentMatch(cleanTitle, it.title) || (it.jp && isConfidentMatch(cleanTitle, it.jp)));
      if (!matched) continue;

      let watchBaseUrl = matched.href;
      if (!watchBaseUrl.startsWith("http")) watchBaseUrl = `${base}${watchBaseUrl}`;
      const epWatchUrl = watchBaseUrl.includes("/ep-") ? watchBaseUrl : (episode === "1" ? watchBaseUrl : `${watchBaseUrl}/ep-${episode}`);

      const pageRes = await fetchWithTimeout(epWatchUrl, {
        headers: {
          "User-Agent": "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36",
          "Referer": `${base}/`
        }
      }, 3500);
      if (!pageRes.ok) continue;
      const pageHtml = await pageRes.text();
      const animeIdMatch = pageHtml.match(/data-anime-id="(\d+)"/) || pageHtml.match(/data-id="(\d+)"/);
      if (!animeIdMatch) continue;
      const animeId = animeIdMatch[1];

      const epListRes = await fetchWithTimeout(`${base}/ajax/episode/list/${animeId}`, {
        headers: {
          "User-Agent": "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36",
          "X-Requested-With": "XMLHttpRequest",
          "Referer": epWatchUrl
        }
      }, 3000);
      if (!epListRes.ok) continue;
      const epListData = await epListRes.json();
      const epListHtml = epListData.result || epListData.html || "";

      const epRegex = new RegExp(`data-num="${episode}"[\\s\\S]*?data-ids="([^"]+)"`, "i");
      const epMatch = epListHtml.match(epRegex) || epListHtml.match(/data-ids="([^"]+)"/);
      if (!epMatch) continue;
      const dataIds = epMatch[1];

      const srvRes = await fetchWithTimeout(`${base}/ajax/server/list?servers=${encodeURIComponent(dataIds)}`, {
        headers: {
          "User-Agent": "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36",
          "X-Requested-With": "XMLHttpRequest",
          "Referer": epWatchUrl
        }
      }, 3000);
      if (!srvRes.ok) continue;
      const srvData = await srvRes.json();
      const srvHtml = srvData.result || srvData.html || "";

      const servers = [];
      const srvItemRegex = /<li[^>]*data-link-id="([^"]+)"[^>]*>([\s\S]*?)<\/li>/gi;
      let m;
      while ((m = srvItemRegex.exec(srvHtml)) !== null) {
        const linkId = m[1];
        const srvName = m[2].replace(/<[^>]+>/g, "").trim();
        const isDub = srvHtml.lastIndexOf('data-type="dub"', m.index) > srvHtml.lastIndexOf('data-type="sub"', m.index);
        servers.push({ linkId, srvName, isDub });
      }
      if (!servers.length) continue;

      const resolveServerItem = async (chosen) => {
        if (!chosen) return null;
        try {
          const getSrvRes = await fetchWithTimeout(`${base}/ajax/server?get=${encodeURIComponent(chosen.linkId)}`, {
            headers: {
              "User-Agent": "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36",
              "X-Requested-With": "XMLHttpRequest",
              "Referer": epWatchUrl
            }
          }, 3000);
          if (!getSrvRes.ok) return null;
          const getSrvData = await getSrvRes.json();
          const embedUrl = getSrvData.result?.url;
          const skipData = getSrvData.result?.skip_data;
          if (!embedUrl) return null;

          const embedRes = await fetchWithTimeout(embedUrl, {
            headers: {
              "User-Agent": "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36",
              "Referer": `${base}/`
            }
          }, 3000);
          if (!embedRes.ok) return null;
          const embedHtml = await embedRes.text();
          const mediaIdMatch = embedHtml.match(/data-id="(\d+)"/) || embedHtml.match(/File\s+(\d+)/);
          if (!mediaIdMatch) return null;
          const mediaId = mediaIdMatch[1];
          const sParam = new URL(embedUrl).searchParams.get("s") || "";

          const sourcesUrl = `https://megaplay.buzz/stream/getSources?id=${mediaId}${sParam ? `&s=${encodeURIComponent(sParam)}` : ""}`;
          const sourcesRes = await fetchWithTimeout(sourcesUrl, {
            headers: {
              "User-Agent": "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36",
              "X-Requested-With": "XMLHttpRequest",
              "Referer": embedUrl,
              "Accept": "application/json, */*"
            }
          }, 3000);
          if (!sourcesRes.ok) return null;
          const sourcesData = await sourcesRes.json();
          if (!sourcesData.enc) return null;

          const decrypted = await decryptMegaPlay(sourcesData.enc);
          if (!decrypted || !decrypted.file) return null;

          const streamUrl = decrypted.file;
          const proxyUrl = await buildSignedProxyUrl(workerOrigin, "/proxy/m3u8", streamUrl, "https://megaplay.buzz/", "", env);

          return {
            serverKey: "onyx",
            server: "Onyx",
            url: proxyUrl,
            rawUrl: streamUrl,
            kind: "hls",
            quality: "1080p",
            audio: chosen.isDub ? "DUB" : "SUB",
            audioLanguage: chosen.isDub ? "English" : "Japanese",
            languageCode: chosen.isDub ? "en" : "ja",
            flag: chosen.isDub ? "\ud83c\uddfa\ud83c\uddf8" : "\ud83c\uddef\ud83c\uddf5",
            headers: { "Referer": "https://megaplay.buzz/" },
            skipIntro: skipData?.intro || sourcesData.intro || null,
            skipOutro: skipData?.outro || sourcesData.outro || null
          };
        } catch (_) {
          return null;
        }
      };

      const wantsDub = reqLang === "en" || reqLang === "dub" || reqLang === "english";
      const wantsSub = reqLang === "ja" || reqLang === "sub" || reqLang === "japanese";

      let chosenList = [];
      if (wantsDub) {
        const dubSrv = servers.find(s => s.isDub) || servers[0];
        chosenList = [dubSrv];
      } else if (wantsSub) {
        const subSrv = servers.find(s => !s.isDub) || servers[0];
        chosenList = [subSrv];
      } else {
        const subSrv = servers.find(s => !s.isDub);
        const dubSrv = servers.find(s => s.isDub);
        if (subSrv) chosenList.push(subSrv);
        if (dubSrv && dubSrv !== subSrv) chosenList.push(dubSrv);
        if (!chosenList.length) chosenList = [servers[0]];
      }

      const results = (await Promise.all(chosenList.map(resolveServerItem))).filter(Boolean);
      if (results.length > 0) return results;
    } catch (_) {}
  }
  return null;
}

// --- KissKH Native Asian Drama & International Resolver (Velvet) -----------

async function resolveKissKH(title, type = "tv", season = "1", episode = "1", workerOrigin = "", env = null) {
  if (!title) return null;
  const cleanTitle = title.replace(/\s*(\(dub\)|\(sub\)|\(raw\)|\[dub\]|\[sub\]|\[raw\])\s*$/gi, "").trim();
  const sNum = parseInt(season, 10) || 1;
  const eNum = parseInt(episode, 10) || 1;

  let searchQuery = cleanTitle;
  if (type !== "movie" && sNum > 1) {
    searchQuery = `${cleanTitle} Season ${sNum}`;
  }

  try {
    let searchRes = await fetchWithTimeout(`https://kisskh.co/api/DramaList/Search?q=${encodeURIComponent(searchQuery)}&type=0`, {
      headers: {
        "User-Agent": "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36",
        "Referer": "https://kisskh.co/"
      }
    }, 3000).then(r => r.json()).catch(() => []);

    if ((!Array.isArray(searchRes) || searchRes.length === 0) && searchQuery !== cleanTitle) {
      searchRes = await fetchWithTimeout(`https://kisskh.co/api/DramaList/Search?q=${encodeURIComponent(cleanTitle)}&type=0`, {
        headers: {
          "User-Agent": "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36",
          "Referer": "https://kisskh.co/"
        }
      }, 3000).then(r => r.json()).catch(() => []);
    }

    if (!Array.isArray(searchRes) || searchRes.length === 0) return null;

    const matchedDramas = searchRes.filter(d => isConfidentMatch(cleanTitle, d.title));
    if (matchedDramas.length === 0) return null;

    const drama = matchedDramas.find(d => {
      const t = (d.title || "").toLowerCase();
      if (sNum > 1 && t.includes(`season ${sNum}`)) return true;
      if (sNum === 1 && !t.includes("season 2") && !t.includes("season 3")) return true;
      return false;
    }) || matchedDramas[0];

    const dramaInfo = await fetchWithTimeout(`https://kisskh.co/api/DramaList/Drama/${drama.id}?isq=false`, {
      headers: {
        "User-Agent": "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36",
        "Referer": "https://kisskh.co/"
      }
    }, 3000).then(r => r.json()).catch(() => null);

    if (!dramaInfo || !Array.isArray(dramaInfo.episodes) || dramaInfo.episodes.length === 0) return null;

    const targetEp = dramaInfo.episodes.find(e => Math.floor(e.number) === eNum) || dramaInfo.episodes[0];
    if (!targetEp) return null;

    const keyRes = await fetchWithTimeout(`https://script.google.com/macros/s/AKfycbzn8B31PuDxzaMa9_CQ0VGEDasFqfzI5bXvjaIZH4DM8DNq9q6xj1ALvZNz_JT3jF0suA/exec?id=${targetEp.id}&version=2.8.10`, {
      headers: { "User-Agent": "Mozilla/5.0" }
    }, 4000).then(r => r.json()).catch(() => null);

    if (!keyRes || !keyRes.key) return null;

    const videoData = await fetchWithTimeout(`https://kisskh.co/api/DramaList/Episode/${targetEp.id}.png?err=false&ts=&time=&kkey=${keyRes.key}`, {
      headers: {
        "User-Agent": "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36",
        "Referer": "https://kisskh.co/"
      }
    }, 3000).then(r => r.json()).catch(() => null);

    const streamUrl = videoData?.Video || videoData?.ThirdParty;
    if (!streamUrl) return null;

    let subtitles = [];
    const subKeyRes = await fetchWithTimeout(`https://script.google.com/macros/s/AKfycbyq6hTj0ZhlinYC6xbggtgo166tp6XaDKBCGtnYk8uOfYBUFwwxBui0sGXiu_zIFmA/exec?id=${targetEp.id}&version=2.8.10`, {
      headers: { "User-Agent": "Mozilla/5.0" }
    }, 3000).then(r => r.json()).catch(() => null);

    if (subKeyRes && subKeyRes.key) {
      const rawSubs = await fetchWithTimeout(`https://kisskh.co/api/Sub/${targetEp.id}?kkey=${subKeyRes.key}`, {
        headers: { "Referer": "https://kisskh.co/" }
      }, 3000).then(r => r.json()).catch(() => []);
      if (Array.isArray(rawSubs)) {
        subtitles = rawSubs.map(s => ({
          url: s.src,
          label: s.label || s.land || "English",
          lang: s.land || s.lang || "en",
          default: !!s.default
        }));
      }
    }

    const dramaTitleLower = (drama.title || "").toLowerCase();
    const isKorean = drama.country === "South Korea" || dramaTitleLower.includes("korean") || /k-?drama/i.test(dramaTitleLower) || drama.id === 4531;
    const isJapanese = drama.country === "Japan" || dramaTitleLower.includes("japanese");
    const proxyUrl = await buildSignedProxyUrl(workerOrigin, "/proxy/m3u8", streamUrl, "https://kisskh.co/", "", env);

    return {
      serverKey: "velvet",
      server: "Velvet",
      url: proxyUrl,
      rawUrl: streamUrl,
      kind: "hls",
      quality: "1080p",
      audio: "SUB",
      audioLanguage: isKorean ? "Korean" : (isJapanese ? "Japanese" : "English"),
      languageCode: isKorean ? "ko" : (isJapanese ? "ja" : "en"),
      flag: isKorean ? "\ud83c\uddf0\ud83c\uddf7" : (isJapanese ? "\ud83c\uddef\ud83c\uddf5" : "\ud83c\uddfa\ud83c\uddf8"),
      headers: { "Referer": "https://kisskh.co/" },
      subtitles: subtitles
    };
  } catch (_) {
    return null;
  }
}

// --- AnimaHD Anime Multi-Language (Portuguese, Spanish, Japanese) -----------

async function resolveAnimaHD(title, episode, workerOrigin, env = null) {
  const results = [];
  if (!title) return results;

  try {
    const clean = encodeURIComponent(title.replace(/[^\w\s]/gi, "").trim());
    const searchUrl = `https://api.animahd.org/search?q=${clean}`;
    const controller = new AbortController();
    const timeout = setTimeout(() => controller.abort(), 2500);

    const res = await fetch(searchUrl, {
      headers: { "User-Agent": "Mozilla/5.0", "Referer": "https://animahd.org/" },
      signal: controller.signal
    });
    clearTimeout(timeout);

    if (res.ok) {
      const data = await res.json();
      const item = data?.results?.[0];
      if (item && item.streams) {
        for (const st of item.streams) {
          if (st.url && st.url.includes(".m3u8")) {
            const lang = st.lang?.toLowerCase().includes("pt") || st.lang?.toLowerCase().includes("portug")
              ? "Portuguese"
              : (st.lang?.toLowerCase().includes("es") || st.lang?.toLowerCase().includes("span") ? "Spanish" : "Japanese");
            const proxyUrl = await buildSignedProxyUrl(workerOrigin, "/proxy/m3u8", st.url, "https://animahd.org/", "", env);
            results.push({
              server: `AnimaHD (${lang})`,
              url: proxyUrl,
              rawUrl: st.url,
              kind: "hls",
              quality: st.quality || "1080p",
              audio: lang === "Japanese" ? "SUB" : "DUB",
              audioLanguage: lang,
              headers: { "Referer": "https://animahd.org/" }
            });
          }
        }
      }
    }
  } catch (_) {}

  return results;
}

// --- Prism Multi-Audio Resolver (MultiEmbed + Videasy Multi-Language HLS) ---

async function resolvePrismMultiAudio(tmdbId, imdbId, type, season, episode, originalLangCode, workerOrigin, env = null) {
  if (!tmdbId && !imdbId) return null;
  const id = tmdbId || imdbId;
  const audioTracks = [];

  try {
    const tmdbParam = (id === tmdbId) ? "&tmdb=1" : "";
    const targetUrl = (type === "tv" || type === "series")
      ? `https://multiembed.mov/?video_id=${id}${tmdbParam}&s=${season}&e=${episode}`
      : `https://multiembed.mov/?video_id=${id}${tmdbParam}`;

    const res = await fetchWithTimeout(targetUrl, {
      headers: {
        "User-Agent": "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36",
        "Referer": "https://multiembed.mov/"
      }
    }, 4000);

    if (res.ok) {
      const html = await res.text();
      const m3u8Matches = html.match(/https?:\/\/[^\s"'<>]+\.m3u8[^\s"'<>]*/gi) || [];
      const langMatches = html.match(/(English|Spanish|Hindi|German|French|Russian|Portuguese|Arabic|Italian|Japanese|Korean|Turkish|Tamil|Telugu|Chinese)/gi) || [];

      for (let i = 0; i < m3u8Matches.length; i++) {
        const rawUrl = m3u8Matches[i];
        const rawLang = langMatches[i] || (i === 0 ? originalLangCode || "English" : null);
        if (!rawLang) continue;

        const langMeta = getLanguageMeta(rawLang, originalLangCode || "en");
        const proxyUrl = await buildSignedProxyUrl(workerOrigin, "/proxy/m3u8", rawUrl, "https://multiembed.mov/", "", env);

        audioTracks.push({
          languageCode: langMeta.code,
          audioLanguage: langMeta.name,
          flag: langMeta.flag,
          url: proxyUrl,
          rawUrl: rawUrl,
          headers: { "Referer": "https://multiembed.mov/" }
        });
      }
    }
  } catch (_) {}

  // Videasy backup if MultiEmbed had no tracks
  try {
    if (audioTracks.length === 0 && tmdbId) {
      const isTv = type === "tv" || type === "series";
      const embedUrl = isTv
        ? `https://player.videasy.net/tv/${tmdbId}/${season}/${episode}`
        : `https://player.videasy.net/movie/${tmdbId}`;

      const res = await fetchWithTimeout(embedUrl, {
        headers: {
          "User-Agent": "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36",
          "Referer": "https://player.videasy.net/"
        }
      }, 3500);

      if (res.ok) {
        const html = await res.text();
        const sourcesMatch = html.match(/https?:\/\/[^\s"'<>]+\.m3u8[^\s"'<>]*/gi) || [];
        const langMeta = getLanguageMeta(originalLangCode || "en");
        for (let i = 0; i < Math.min(sourcesMatch.length, 2); i++) {
          const m3u8Url = sourcesMatch[i];
          const proxyUrl = await buildSignedProxyUrl(workerOrigin, "/proxy/m3u8", m3u8Url, "https://player.videasy.net/", "", env);
          audioTracks.push({
            languageCode: langMeta.code,
            audioLanguage: langMeta.name,
            flag: langMeta.flag,
            url: proxyUrl,
            rawUrl: m3u8Url,
            headers: { "Referer": "https://player.videasy.net/" }
          });
        }
      }
    }
  } catch (_) {}

  if (audioTracks.length === 0) return null;

  const primaryTrack = audioTracks[0];
  return {
    serverKey: "prism",
    server: "Prism (multi-audio)",
    url: primaryTrack.url,
    rawUrl: primaryTrack.rawUrl,
    kind: "hls",
    quality: "1080p",
    audio: primaryTrack.languageCode === "ja" ? "SUB" : "DUB",
    audioLanguage: primaryTrack.audioLanguage,
    languageCode: primaryTrack.languageCode,
    flag: audioTracks.length > 1 ? "\ud83c\udf10" : primaryTrack.flag,
    isMultiAudio: audioTracks.length > 1,
    audioTracks: audioTracks,
    headers: primaryTrack.headers
  };
}

// --- Fallback Resolver (Solara / 2Embed / Vidsrc) ----------------------------
// Note: videm.buzz returns HTTP 403 to Cloudflare Worker datacenter egress IPs,
// so Android resolves videm.buzz directly on-device via AnimarvleStreamSource.resolveVidemDirect().

async function resolveFallbackHls(tmdbId, imdbId, type, season, episode, workerOrigin, mediaOriginalLanguage = "", env = null, reqLang = "") {
  if (!tmdbId && !imdbId) return [];

  const results = [];
  const id = tmdbId || imdbId;

  try {
    const embedUrl = (type === "tv" || type === "series")
      ? `https://www.2embed.cc/embedtv/${id}&s=${season}&e=${episode}`
      : `https://www.2embed.cc/embed/${id}`;

    const res = await fetchWithTimeout(embedUrl, {
      headers: { "User-Agent": "Mozilla/5.0", "Referer": "https://2embed.cc/" }
    }, 3500);

    if (res.ok) {
      const html = await res.text();
      const m3u8Match = html.match(/https?:\/\/[^\s"'<>]+\.m3u8[^\s"'<>]*/i);
      if (m3u8Match) {
        const rawUrl = m3u8Match[0];
        const proxyUrl = await buildSignedProxyUrl(workerOrigin, "/proxy/m3u8", rawUrl, "https://2embed.cc/", "", env);
        const defaultLang = type === "anime" ? "ja" : "en";
        const langMeta = getLanguageMeta(mediaOriginalLanguage || defaultLang);
        results.push({
          serverKey: "solara",
          server: "Solara",
          url: proxyUrl,
          rawUrl: rawUrl,
          kind: "hls",
          quality: "720p",
          qualities: { "720p": proxyUrl },
          audio: langMeta.code === "ja" ? "SUB" : "DUB",
          audioLanguage: langMeta.name,
          languageCode: langMeta.code,
          flag: langMeta.flag,
          headers: { "Referer": "https://2embed.cc/" }
        });
      }
    }
  } catch (_) {}

  return results;
}

// --- Videasy Multi-Audio Hybrid Resolver (TMDB Catalog) ---------------------

async function resolveVideasyMultiAudio(type, tmdbId, season, episode, workerOrigin, mediaOriginalLanguage = "", env = null) {
  if (!tmdbId) return [];
  const results = [];
  const isTv = type === "tv" || type === "series";

  try {
    const embedUrl = isTv
      ? `https://player.videasy.net/tv/${tmdbId}/${season}/${episode}`
      : `https://player.videasy.net/movie/${tmdbId}`;

    const res = await fetchWithTimeout(embedUrl, {
      headers: {
        "User-Agent": "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36",
        "Referer": "https://player.videasy.net/"
      }
    }, 3500);

    if (res.ok) {
      const html = await res.text();
      const sourcesMatch = html.match(/https?:\/\/[^\s"'<>]+\.m3u8[^\s"'<>]*/gi) || [];
      const defaultLang = type === "anime" ? "Japanese" : "English";
      const langPair = resolveLanguagePair(mediaOriginalLanguage, defaultLang);

      for (let i = 0; i < Math.min(sourcesMatch.length, 2); i++) {
        const m3u8Url = sourcesMatch[i];
        if (!m3u8Url.includes(".m3u8")) continue;
        const proxyUrl = await buildSignedProxyUrl(workerOrigin, "/proxy/m3u8", m3u8Url, "https://player.videasy.net/", "", env);
        results.push({
          server: `Videasy (CDN ${i + 1})`,
          url: proxyUrl,
          rawUrl: m3u8Url,
          kind: "hls",
          quality: "1080p",
          audio: "SUB",
          audioLanguage: langPair.name,
          languageCode: langPair.code,
          headers: { "Referer": "https://player.videasy.net/" }
        });
      }
    }
  } catch (_) {}

  return results;
}

// --- Hindi & Bollywood Stream Resolver (MoviesMod Live Scraper) ---

async function resolveHindiStreams(title, year, type, season, episode, workerOrigin, env = null) {
  const results = [];
  if (!title) return results;

  try {
    const cleanTitle = title.replace(/\s*(\(dub\)|\(sub\)|\(raw\)|\[dub\]|\[sub\]|\[raw\])\s*$/gi, "").trim();
    const searchUrl = `https://moviesmod.zone/?s=${encodeURIComponent(cleanTitle)}`;
    const searchRes = await fetchWithTimeout(searchUrl, {
      headers: { "User-Agent": "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36" }
    }, 4000);

    if (!searchRes.ok) return results;
    const searchHtml = await searchRes.text();

    // Match articles/posts
    const postMatches = [...searchHtml.matchAll(/<a\s+href="([^"]+)"\s+title="([^"]+)"/g)];
    let postUrl = null;
    for (const m of postMatches) {
      const href = m[1];
      const t = m[2].toLowerCase();
      if (t.includes("hindi") || t.includes("dual audio")) {
        postUrl = href;
        break;
      }
    }
    if (!postUrl && postMatches.length > 0) {
      postUrl = postMatches[0][1];
    }
    if (!postUrl) return results;

    // Fetch post page
    const postRes = await fetchWithTimeout(postUrl, {
      headers: { "User-Agent": "Mozilla/5.0" }
    }, 3500);
    if (!postRes.ok) return results;
    const postHtml = await postRes.text();

    const isTv = type === "tv" || type === "series";
    let targetLink = null;

    if (isTv) {
      // Find episode links archive
      const archiveMatches = [...postHtml.matchAll(/href="([^"]*episodes\.modpro\.blog\/archives\/[^"]*)"/g)];
      if (archiveMatches.length === 0) return results;
      const sNum = parseInt(season || "1", 10);
      const eNum = parseInt(episode || "1", 10);
      const archiveUrl = archiveMatches[Math.min(sNum - 1, archiveMatches.length - 1)][1];

      const archRes = await fetchWithTimeout(archiveUrl, {
        headers: { "User-Agent": "Mozilla/5.0" }
      }, 3500);
      if (!archRes.ok) return results;
      const archHtml = await archRes.text();

      const epLinks = [...archHtml.matchAll(/<a\s+[^>]*href="([^"]+)"[^>]*>([\s\S]*?)<\/a>/g)];
      for (const el of epLinks) {
        const href = el[1];
        const text = el[2].replace(/<[^>]+>/g, "").trim().toLowerCase();
        if (text.includes(`episode ${eNum}`) || text === `episode ${eNum}` || text.includes(`ep ${eNum}`)) {
          targetLink = href;
          break;
        }
      }
      if (!targetLink) {
        const sidLinks = epLinks.filter(el => el[1].includes("?sid="));
        if (sidLinks.length >= eNum) {
          targetLink = sidLinks[eNum - 1][1];
        } else if (sidLinks.length > 0) {
          targetLink = sidLinks[0][1];
        }
      }
    } else {
      // For movies, find direct fastdl or driveseed links
      const movieBtns = [...postHtml.matchAll(/<a\s+[^>]*href="([^"]+)"[^>]*>([\s\S]*?)<\/a>/g)];
      for (const el of movieBtns) {
        if (el[1].includes("?sid=") || el[1].includes("driveseed") || el[1].includes("archives")) {
          targetLink = el[1];
          break;
        }
      }
    }

    if (!targetLink) return results;

    // Follow naukriadda / driveseed bypasser
    let curUrl = targetLink;
    let docRes = await fetchWithTimeout(curUrl, {
      headers: { "User-Agent": "Mozilla/5.0" }
    }, 3500);
    let html = await docRes.text();

    for (let step = 0; step < 5; step++) {
      const formMatch = html.match(/<form[^>]+id=["'](lp-[^"']+|landing)["'][^>]*action=["']([^"']+)["']/i);
      if (!formMatch) break;
      const action = formMatch[2];
      const inputMatches = [...html.matchAll(/<input[^>]+name=["']([^"']+)["'][^>]+value=["']([^"']*)["']/g)];
      const body = new URLSearchParams();
      for (const inp of inputMatches) {
        body.append(inp[1], inp[2]);
      }

      docRes = await fetchWithTimeout(action, {
        method: "POST",
        headers: {
          "User-Agent": "Mozilla/5.0",
          "Content-Type": "application/x-www-form-urlencoded",
          "Referer": curUrl
        },
        body: body.toString()
      }, 3500);
      curUrl = docRes.url;
      html = await docRes.text();
    }

    const scriptMatch = html.match(/<script[^>]*>([\s\S]*?go=[\s\S]*?href[\s\S]*?)<\/script>/i);
    if (!scriptMatch) return results;
    const scriptContent = scriptMatch[1];
    const hrefMatch = scriptContent.match(/["']href["']\s*,\s*["']([^"']+)["']/);
    if (!hrefMatch) return results;
    const nextUrl = hrefMatch[1].replace(/\\\//g, "/");
    const urlObj = new URL(nextUrl);
    const cookieName = urlObj.searchParams.get("lp_go") || urlObj.searchParams.get("go");
    const cookieRegex = new RegExp(`["']${cookieName}["']\\s*,\\s*["']([^"']+)["']`);
    const valMatch = scriptContent.match(cookieRegex);
    if (!valMatch) return results;
    const cookieVal = valMatch[1].replace(/\\\//g, "/");

    const nextRes = await fetchWithTimeout(nextUrl, {
      headers: {
        "User-Agent": "Mozilla/5.0",
        "Referer": curUrl,
        "Cookie": `${cookieName}=${cookieVal}`
      }
    }, 3500);
    const nextHtml = await nextRes.text();

    const refMatch = nextHtml.match(/content=["'][^"']*url\s*=\s*([^"'\s>]+)/i);
    const locMatch = nextHtml.match(/location\.replace\(["']([^"']+)["']/);
    const target = (refMatch && refMatch[1]) || (locMatch && locMatch[1]);
    if (!target) return results;
    const cleanTarget = target.replace(/\\\//g, "/");

    const destRes = await fetchWithTimeout(cleanTarget, {
      headers: { "User-Agent": "Mozilla/5.0", "Referer": nextUrl }
    }, 3500);
    const destHtml = await destRes.text();

    let mediaPath = null;
    if (destHtml.includes('replace("')) {
      mediaPath = destHtml.split('replace("')[1].split('"')[0];
    }
    if (!mediaPath) return results;

    const mediaUrl = `https://${new URL(destRes.url).host}${mediaPath}`;
    const mediaRes = await fetchWithTimeout(mediaUrl, {
      headers: { "User-Agent": "Mozilla/5.0", "Referer": destRes.url }
    }, 3500);
    const mediaHtml = await mediaRes.text();

    const btnMatches = [...mediaHtml.matchAll(/<a[^>]+href=["']([^"']+)["'][^>]*>([\s\S]*?)<\/a>/g)];
    for (const b of btnMatches) {
      const href = b[1];
      const text = b[2].replace(/<[^>]+>/g, "").trim();
      if (href.includes("instant.video-gen") || href.includes("cdn.video-gen") || href.includes("video-seed.dev")) {
        let streamUrl = null;
        try {
          const headRes = await fetchWithTimeout(href, {
            method: "HEAD",
            redirect: "manual",
            headers: { "User-Agent": "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36" }
          }, 4000);
          const loc = headRes.headers.get("Location");
          if (loc) {
            const locUrl = new URL(loc);
            streamUrl = locUrl.searchParams.get("url") || loc;
          }
        } catch (_) {}

        // Strict guard: only emit direct download streams (e.g. googleusercontent), never raw HTML pages
        if (streamUrl && !streamUrl.includes("video-gen.xyz") && !streamUrl.includes("driveseed.org")) {
          const proxyStreamUrl = await buildSignedProxyUrl(workerOrigin, "/proxy/video", streamUrl, "", "", env);
          results.push({
            server: `MoviesMod (Hindi) - ${text || "Dual Audio"}`,
            url: proxyStreamUrl,
            rawUrl: streamUrl,
            kind: "mkv",
            quality: "1080p",
            audio: "DUB",
            audioLanguage: "Hindi",
            languageCode: "hi"
          });
          if (results.length >= 2) break;
        }
      }
    }
  } catch (_) {}

  return results;
}

// --- Spanish Stream Resolver (PelisPlusHD Live Scraper) --------

async function resolveSpanishStreams(title, type, tmdbId, season, episode, workerOrigin) {
  const results = [];
  if (!title) return results;

  try {
    const cleanTitle = title.replace(/\s*(\(dub\)|\(sub\)|\(raw\)|\[dub\]|\[sub\]|\[raw\])\s*$/gi, "").trim();
    const searchUrl = `https://pelisplushd.bz/search?s=${encodeURIComponent(cleanTitle)}`;
    const controller = new AbortController();
    const timeout = setTimeout(() => controller.abort(), 4000);

    const searchRes = await fetch(searchUrl, {
      headers: { "User-Agent": "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36" },
      signal: controller.signal
    });
    clearTimeout(timeout);

    if (!searchRes.ok) return results;
    const searchHtml = await searchRes.text();

    const isTv = type === "tv" || type === "series";
    let targetEpUrl = null;

    if (isTv) {
      const serieMatch = searchHtml.match(/href="(https:\/\/pelisplushd\.bz\/serie\/[^"]+)"/i);
      if (serieMatch) {
        targetEpUrl = `${serieMatch[1]}/temporada/${season || 1}/capitulo/${episode || 1}`;
      }
    } else {
      const movieMatch = searchHtml.match(/href="(https:\/\/pelisplushd\.bz\/pelicula\/[^"]+)"/i);
      if (movieMatch) {
        targetEpUrl = movieMatch[1];
      }
    }

    if (!targetEpUrl) return results;

    const epRes = await fetch(targetEpUrl, {
      headers: { "User-Agent": "Mozilla/5.0" }
    });
    if (!epRes.ok) return results;
    const epHtml = await epRes.text();

    const videoMatches = [...epHtml.matchAll(/video\[\d+\]\s*=\s*['"]([^'"]+)['"]/g)];
    for (let i = 0; i < videoMatches.length; i++) {
      const u = videoMatches[i][1];
      if (u.includes("embed69.org") || !u.startsWith("http")) continue;
      if (u.includes(".m3u8") || u.includes(".mp4")) {
        results.push({
          server: `PelisPlus (Spanish) - Server ${i + 1}`,
          url: u,
          rawUrl: u,
          kind: u.includes(".m3u8") ? "hls" : "mp4",
          quality: "1080p",
          audio: "DUB",
          audioLanguage: "Spanish",
          languageCode: "es"
        });
      }
      if (results.length >= 2) break;
    }
  } catch (_) {}

  return results;
}

// --- Arabic Stream Resolver (EgyDead Live Scraper) --------

async function resolveArabicStreams(title, type, season, episode, workerOrigin) {
  const results = [];
  if (!title) return results;

  try {
    const cleanTitle = title.replace(/\s*(\(dub\)|\(sub\)|\(raw\)|\[dub\]|\[sub\]|\[raw\])\s*$/gi, "").trim();
    const searchUrl = `https://egydead.space/?s=${encodeURIComponent(cleanTitle)}`;
    const controller = new AbortController();
    const timeout = setTimeout(() => controller.abort(), 4000);

    const searchRes = await fetch(searchUrl, {
      headers: { "User-Agent": "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36" },
      signal: controller.signal
    });
    clearTimeout(timeout);

    if (!searchRes.ok) return results;
    const searchHtml = await searchRes.text();

    const linkMatches = [...searchHtml.matchAll(/<a\s+[^>]*href="(https:\/\/egydead\.space\/[^"]+)"[^>]*>/gi)];
    let targetUrl = null;
    for (const m of linkMatches) {
      const u = m[1];
      if (type === "tv" && (u.includes("season") || u.includes("series") || u.includes("episode"))) {
        targetUrl = u;
        break;
      } else if (type !== "tv" && u.includes("movie")) {
        targetUrl = u;
        break;
      }
    }
    if (!targetUrl && linkMatches.length > 0) {
      targetUrl = linkMatches[0][1];
    }

    if (targetUrl) {
      const postRes = await fetch(targetUrl, {
        headers: { "User-Agent": "Mozilla/5.0" }
      });
      if (postRes.ok) {
        const postHtml = await postRes.text();
        const iframes = [...postHtml.matchAll(/<iframe[^>]+src="([^"]+)"/gi)];
        for (let i = 0; i < iframes.length; i++) {
          const src = iframes[i][1];
          results.push({
            server: `EgyDead (Arabic) - Server ${i + 1}`,
            url: src,
            rawUrl: src,
            kind: src.includes(".m3u8") ? "hls" : "mp4",
            quality: "1080p",
            audio: "DUB",
            audioLanguage: "Arabic",
            languageCode: "ar"
          });
          if (results.length >= 2) break;
        }
      }
    }
  } catch (_) {}

  return results;
}

// --- Chinese / Donghua Stream Resolver (DonghuaStream / LuciferDonghua) -----

async function resolveDonghuaStreams(title, episode, workerOrigin, env = null) {
  const results = [];
  if (!title) return results;

  try {
    const clean = encodeURIComponent(title.trim());
    const searchUrl = `https://donghuastream.org/api/search?q=${clean}`;
    const controller = new AbortController();
    const timeout = setTimeout(() => controller.abort(), 3000);

    const res = await fetch(searchUrl, {
      headers: { "User-Agent": "Mozilla/5.0" },
      signal: controller.signal
    });
    clearTimeout(timeout);

    if (res.ok) {
      const data = await res.json();
      const item = data?.results?.[0];
      if (item && item.url) {
        const rawUrl = item.url;
        const proxyUrl = await buildSignedProxyUrl(workerOrigin, "/proxy/m3u8", rawUrl, "https://donghuastream.org/", "", env);
        results.push({
          server: "DonghuaStream (Chinese)",
          url: proxyUrl,
          rawUrl: rawUrl,
          kind: "hls",
          quality: "1080p",
          audio: "SUB",
          audioLanguage: "Chinese",
          languageCode: "zh",
          headers: { "Referer": "https://donghuastream.org/" }
        });
      }
    }
  } catch (_) {}

  return results;
}

// --- Adult Anime & OVA Stream Resolvers ------------------------------------

function getTitleCandidates(rawTitle, romaji = "", synonyms = []) {
  const allTitles = [romaji, rawTitle, ...synonyms].filter(Boolean);
  const cands = [];

  for (const raw of allTitles) {
    const trimmed = (raw || "").trim();
    if (!trimmed) continue;

    const fullClean = trimmed.replace(/[^\w\s]/gi, " ").replace(/\s+/g, " ").trim();
    if (fullClean && !cands.includes(fullClean)) cands.push(fullClean);

    const parts = trimmed.split(/[:\-\–\—\~]/).map(s => s.replace(/[^\w\s]/gi, " ").replace(/\s+/g, " ").trim()).filter(Boolean);
    if (parts.length > 0 && parts[0] && !cands.includes(parts[0])) {
      cands.push(parts[0]);
    }
    if (parts.length > 1 && parts[1] && parts[1].length > 3 && !cands.includes(parts[1])) {
      cands.push(parts[1]);
    }

    const noSuffix = trimmed.replace(/\b(the animation|ova|special|movie)\b/gi, "").replace(/[^\w\s]/gi, " ").replace(/\s+/g, " ").trim();
    if (noSuffix && !cands.includes(noSuffix)) {
      cands.push(noSuffix);
    }

    // Collapse duplicate letters (e.g. "Fella" -> "Fela")
    const normDouble = fullClean.replace(/([a-zA-Z])\1+/g, "$1");
    if (normDouble && !cands.includes(normDouble)) {
      cands.push(normDouble);
    }

    if (parts.length > 0) {
      const p0Norm = parts[0].replace(/([a-zA-Z])\1+/g, "$1");
      if (!cands.includes(p0Norm)) cands.push(p0Norm);
      const p0NoSpace = parts[0].replace(/\s+/g, "");
      if (p0NoSpace && p0NoSpace.length > 3 && !cands.includes(p0NoSpace)) cands.push(p0NoSpace);
    }
  }

  return cands;
}

function isConfidentMatch(targetTitle, candidateTitle) {
  if (!targetTitle || !candidateTitle) return false;
  const normalize = (s) => s.toLowerCase()
    .replace(/[^\w\s]/g, " ")
    .replace(/\b(the|animation|ova|special|movie|series|episode|ep|hd|sub|dub|raw)\b/g, " ")
    .replace(/([a-z])\1+/g, "$1") // fella -> fela
    .replace(/\s+/g, " ")
    .trim();

  const normTarget = normalize(targetTitle);
  const normCand = normalize(candidateTitle);

  if (!normTarget || !normCand) return false;
  if (normTarget === normCand) return true;
  if (normCand.includes(normTarget) || normTarget.includes(normCand)) {
    if (normTarget.length >= 4) return true;
  }

  // Also check without spaces (e.g. "joshi ochi" vs "joshiochi", "onichichi" vs "oni chichi")
  const noSpaceTarget = normTarget.replace(/\s+/g, "");
  const noSpaceCand = normCand.replace(/\s+/g, "");
  if (noSpaceTarget.length >= 4 && (noSpaceCand.includes(noSpaceTarget) || noSpaceTarget.includes(noSpaceCand))) {
    return true;
  }

  const targetTokens = normTarget.split(" ").filter(w => w.length >= 3 && !["and", "the", "for", "with", "sex", "all"].includes(w));
  const candTokens = normCand.split(" ").filter(w => w.length >= 3 && !["and", "the", "for", "with", "sex", "all"].includes(w));
  if (targetTokens.length === 0 || candTokens.length === 0) return false;

  const matches = targetTokens.filter(t => candTokens.some(c => c === t || (c.length >= 4 && t.length >= 4 && (c.includes(t) || t.includes(c)))));
  const minMatchesRequired = Math.min(candTokens.length, 2);
  const ratio = matches.length / Math.max(targetTokens.length, candTokens.length);
  return matches.length >= minMatchesRequired && ratio >= 0.4;
}

async function resolveAdultAnimeStreams(title, episode, workerOrigin, romaji = "", synonyms = [], env = null) {
  const results = [];
  if (!title && !romaji) return results;

  const epNum = parseInt(episode, 10) || 1;
  const candidates = getTitleCandidates(title, romaji, synonyms);

  // 1. Primary Engine A: HentaiNi (Open Strapi REST API with direct HLS m3u8)
  try {
    for (const cand of candidates) {
      const apiUrl = `https://admin.hentaini.com/api/series?_q=${encodeURIComponent(cand)}&populate=*`;
      const apiRes = await fetchWithTimeout(apiUrl, {
        headers: {
          "User-Agent": "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36",
          "Accept": "application/json"
        }
      }, 5000);

      if (!apiRes.ok) continue;
      const apiJson = await apiRes.json();
      const seriesList = apiJson.data || [];
      if (seriesList.length === 0) continue;

      const matchedSeries = seriesList.find(s => {
        const titlesToCheck = [
          s.title,
          s.title_english,
          s.title_romaji,
          s.title_japanese
        ].filter(Boolean);
        return titlesToCheck.some(t => candidates.some(c => isConfidentMatch(c, t)));
      });
      if (!matchedSeries) continue;

      const episodes = matchedSeries.episodes || [];
      const ep = episodes.find(e => e.episode_number === epNum);
      if (!ep || !ep.players) continue;

      let players = [];
      try {
        players = typeof ep.players === "string" ? JSON.parse(ep.players) : ep.players;
      } catch (_) {}

      const hls = players.find(p => p.name?.toUpperCase() === "HLS" && p.url);
      if (hls) {
        const proxyUrl = await buildSignedProxyUrl(workerOrigin, "/proxy/m3u8", hls.url, "https://hentaini.com/", "", env);
        results.push({
          server: "Spiral",
          url: proxyUrl,
          rawUrl: hls.url,
          kind: "hls",
          quality: "1080p",
          audio: "SUB",
          audioLanguage: "Japanese",
          languageCode: "ja",
          headers: {
            "Referer": "https://hentaini.com/",
            "Origin": "https://hentaini.com"
          }
        });
        break;
      }
    }
  } catch (_) {}

  // 2. Primary Engine B: HentaiMama (Direct 720p MP4 from gdvid)
  try {
    for (const cand of candidates) {
      const searchUrl = `https://hentaimama.io/?s=${encodeURIComponent(cand)}`;
      const searchRes = await fetchWithTimeout(searchUrl, {
        headers: { "User-Agent": "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36" }
      }, 3500);

      if (!searchRes.ok) continue;
      const searchHtml = await searchRes.text();

      let tvLinks = Array.from(new Set(searchHtml.match(/https:\/\/hentaimama\.io\/tvshows\/[^"'\s]+/gi) || []));
      let epUrl = null;

      if (tvLinks.length > 0) {
        const showUrl = tvLinks.find(l => candidates.some(c => isConfidentMatch(c, l.replace(/-/g, " ")))) || (tvLinks.length === 1 ? tvLinks[0] : null);
        if (showUrl) {
          const showRes = await fetchWithTimeout(showUrl, {
            headers: { "User-Agent": "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36" }
          }, 3500);
          if (showRes.ok) {
            const showHtml = await showRes.text();
            const epLinks = Array.from(new Set(showHtml.match(/https:\/\/hentaimama\.io\/episodes\/[^"'\s]+/gi) || []));
            epUrl = epLinks.find(l => l.endsWith(`-episode-${epNum}/`) || l.includes(`episode-${epNum}`) || l.includes(`-${epNum}/`));
          }
        }
      }

      if (!epUrl) {
        const directEps = Array.from(new Set(searchHtml.match(/https:\/\/hentaimama\.io\/episodes\/[^"'\s]+/gi) || []));
        epUrl = directEps.find(l => candidates.some(c => isConfidentMatch(c, l.replace(/-/g, " "))) && (l.includes(`episode-${epNum}`) || l.includes(`-${epNum}/`)));
      }

      if (!epUrl) continue;

      const epRes = await fetchWithTimeout(epUrl, {
        headers: { "User-Agent": "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36" }
      }, 3500);
      if (!epRes.ok) continue;
      const epHtml = await epRes.text();

      const postMatch = epHtml.match(/data-post="(\d+)"/i) || epHtml.match(/a:\s*['"](\d+)['"]/i);
      const postId = postMatch ? postMatch[1] : null;
      if (!postId) continue;

      const form = new URLSearchParams();
      form.append("action", "get_player_contents");
      form.append("a", postId);
      form.append("i", "1");

      const ajaxRes = await fetchWithTimeout("https://hentaimama.io/wp-admin/admin-ajax.php", {
        method: "POST",
        headers: {
          "Content-Type": "application/x-www-form-urlencoded; charset=UTF-8",
          "User-Agent": "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36",
          "Referer": epUrl,
          "X-Requested-With": "XMLHttpRequest"
        },
        body: form.toString()
      }, 3500);

      if (!ajaxRes.ok) continue;
      const ajaxData = await ajaxRes.text();
      let embedUrl = null;
      try {
        const items = JSON.parse(ajaxData);
        const iframeHtml = items.find(x => x && x.includes("src="));
        const embedMatch = iframeHtml?.match(/src="([^"]+)"/i);
        embedUrl = embedMatch ? embedMatch[1].replace(/&#038;/g, "&").replace(/&amp;/g, "&") : null;
      } catch (_) {}

      if (!embedUrl) continue;

      const embedRes = await fetchWithTimeout(embedUrl, {
        headers: {
          "User-Agent": "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36",
          "Referer": epUrl
        }
      }, 3500);

      if (!embedRes.ok) continue;
      const embedHtml = await embedRes.text();
      const fileMatch = embedHtml.match(/"file":\s*"([^"]+)"/i) ||
                        embedHtml.match(/file:\s*["']([^"']+\.(?:mp4|m3u8)[^"']*)["']/i);

      if (fileMatch) {
        const streamUrl = fileMatch[1].replace(/\\\//g, "/");
        const isM3u8 = streamUrl.includes(".m3u8");
        const proxyUrl = await buildSignedProxyUrl(
          workerOrigin,
          isM3u8 ? "/proxy/m3u8" : "/proxy/video",
          streamUrl,
          "https://hentaimama.io/",
          "",
          env
        );

        if (!results.some(r => r.server === "Spiral")) {
          results.push({
            server: "Spiral",
            url: proxyUrl,
            rawUrl: streamUrl,
            kind: isM3u8 ? "hls" : "mp4",
            quality: "720p",
            audio: "SUB",
            audioLanguage: "Japanese",
            languageCode: "ja",
            headers: { "Referer": "https://hentaimama.io/" }
          });
        }

        results.push({
          server: "Turbo",
          url: streamUrl,
          rawUrl: streamUrl,
          kind: isM3u8 ? "hls" : "mp4",
          quality: "720p",
          audio: "SUB",
          audioLanguage: "Japanese",
          languageCode: "ja",
          headers: { "Referer": "https://hentaimama.io/" }
        });

        break;
      }
    }
  } catch (_) {}

  // 3. Secondary Fallback: AnimeSex (Clean-Tube-Player direct MP4)
  if (results.length === 0) {
    try {
      for (const cand of candidates) {
        const distinctiveWords = cand.split(/\s+/).filter(w => {
          const l = w.toLowerCase();
          return l.length >= 3 && !["sex", "and", "the", "for", "with", "all", "xxx", "porn", "hentai", "episode"].includes(l);
        });
        if (distinctiveWords.length === 0) continue;
        const query = distinctiveWords.slice(0, 3).join(" ");
        const searchUrl = `https://animesex.club/search/${encodeURIComponent(query)}/`;

        const searchRes = await fetchWithTimeout(searchUrl, {
          headers: { "User-Agent": "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36" }
        }, 3500);

        if (searchRes.ok) {
          const searchHtml = await searchRes.text();
          const videoLinks = Array.from(new Set(searchHtml.match(/https:\/\/animesex\.club\/video\/[^"'\s]+/gi) || []));

          const targetUrl = videoLinks.find(l => {
            const slug = l.replace(/-/g, " ").toLowerCase();
            const titleMatches = candidates.some(c => isConfidentMatch(c, slug));
            const hasEp = slug.includes(`episode ${epNum}`) || slug.includes(` ${epNum} `) || slug.includes(` 0${epNum} `) || l.includes(`-${epNum}/`) || l.includes(`-0${epNum}/`) || l.includes(`-${epNum}-`) || l.includes(`-0${epNum}-`);
            return titleMatches && hasEp;
          });

          if (targetUrl) {
            const vRes = await fetchWithTimeout(targetUrl, {
              headers: { "User-Agent": "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36" }
            }, 3500);

            if (vRes.ok) {
              const vHtml = await vRes.text();
              const iframeMatch = vHtml.match(/src="([^"]+player-x\.php\?q=[^"]+)"/i) ||
                                  vHtml.match(/src="(https:\/\/clean-tube-player\.com\/[^"]+)"/i);
              if (iframeMatch) {
                let pUrl = iframeMatch[1];
                if (pUrl.startsWith("//")) pUrl = "https:" + pUrl;
                const qMatch = pUrl.match(/q=([^&]+)/);
                if (qMatch) {
                  const b64 = qMatch[1];
                  const rawDecoded = atob(b64);
                  const unescaped = decodeURIComponent(rawDecoded);
                  const srcMatch = unescaped.match(/src=["']([^"']+\.mp4[^"']*)["']/i);
                  if (srcMatch) {
                    const directMp4 = srcMatch[1];
                    const proxyUrl = await buildSignedProxyUrl(workerOrigin, "/proxy/video", directMp4, "https://animesex.club/", "", env);
                    results.push({
                      server: "Spiral",
                      url: proxyUrl,
                      rawUrl: directMp4,
                      kind: "mp4",
                      quality: "720p",
                      audio: "SUB",
                      audioLanguage: "Japanese",
                      languageCode: "ja"
                    });
                    results.push({
                      server: "Turbo",
                      url: directMp4,
                      rawUrl: directMp4,
                      kind: "mp4",
                      quality: "720p",
                      audio: "SUB",
                      audioLanguage: "Japanese",
                      languageCode: "ja"
                    });
                    break;
                  }
                }
              }
            }
          }
        }
      }
    } catch (_) {}
  }

  return results;
}

// --- Video Partial Content (HTTP 206) Proxy ---------------------------------

async function handleVideoProxy(request, url, env = null) {
  const targetUrl = url.searchParams.get("url") || "";
  const rawReferer = url.searchParams.get("referer") || "";
  const rawOrigin = url.searchParams.get("origin") || "";
  const exp = url.searchParams.get("exp") || "";
  const sig = url.searchParams.get("sig") || "";

  const auth = await isAuthorizedProxyRequest("/proxy/video", targetUrl, rawReferer, rawOrigin, exp, sig, env);
  if (isProxyRequestRateLimited(request, auth)) {
    return rateLimitResponse();
  }
  if (!auth.authorized) {
    return jsonResponse({ error: "Missing or invalid url parameter" }, 400);
  }

  const upstreamHeaders = buildChrome133Headers(rawReferer, rawOrigin);
  if (targetUrl.includes("vidlink") || targetUrl.includes("hakunaymatata")) {
    upstreamHeaders["Origin"] = "https://vidlink.pro";
    upstreamHeaders["Referer"] = "https://vidlink.pro/";
  }

  // Forward Range request from ExoPlayer for byte-slice streaming (800ms start)
  const clientRange = request.headers.get("Range");
  if (clientRange) {
    upstreamHeaders["Range"] = clientRange;
  }

  try {
    const { response: res } = await fetchWithChrome403Retry(targetUrl, upstreamHeaders, 10000, auth.resolverSigned, {
      cf: { cacheTtl: 86400, cacheEverything: true }
    });

    const responseHeaders = new Headers();
    Object.entries(corsHeaders()).forEach(([k, v]) => responseHeaders.set(k, v));
    
    // Copy critical streaming headers for ExoPlayer
    const copyHeaders = ["content-type", "content-length", "content-range", "accept-ranges", "cache-control", "last-modified", "etag"];
    copyHeaders.forEach(h => {
      const v = res.headers.get(h);
      if (v) responseHeaders.set(h, v);
    });

    responseHeaders.set("Accept-Ranges", "bytes");
    responseHeaders.set("Access-Control-Expose-Headers", "Content-Range, Content-Length, Accept-Ranges, Content-Type");

    return new Response(res.body, {
      status: res.status,
      statusText: res.statusText,
      headers: responseHeaders
    });
  } catch (err) {
    return jsonResponse({ error: "Upstream video fetch failed", detail: err.message }, 502);
  }
}

// --- M3U8 Playlist Proxy & Header Injection --------------------------------

async function replaceAsync(str, regex, asyncFn) {
  const matches = [];
  str.replace(regex, (match, ...args) => {
    matches.push({ match, args });
    return match;
  });
  if (!matches.length) return str;
  const replacements = await Promise.all(matches.map(m => asyncFn(m.match, ...m.args)));
  let idx = 0;
  return str.replace(regex, () => replacements[idx++]);
}

async function rewriteUriHelper(rawUri, playlistBaseUrl, workerOrigin, rawReferer, rawOrigin, forcePlaylist = false, allowSign = false, env = null) {
  const trimmed = rawUri.trim();
  let abs;
  try {
    abs = new URL(trimmed, playlistBaseUrl).toString();
  } catch (_) {
    return trimmed;
  }

  // Preserve non-HTTP schemes like DRM skd:// or inline data:, never proxy them
  if (!/^https?:\/\//i.test(abs)) {
    return trimmed;
  }

  if (isPrivateOrBlockedHost(abs)) {
    throw new Error("Playlist contains blocked private destination");
  }

  // Signing oracle prevention: unsigned allowlisted playlists MUST NOT sign unlisted targets
  if (!allowSign && !isAllowedTargetUrl(abs)) {
    throw new Error("Playlist references unauthorized destination");
  }

  const isPlaylist =
    forcePlaylist ||
    /\.(m3u8|m3u)(\?|$)/i.test(abs) ||
    abs.includes(".m3u8");
  const endpoint = isPlaylist ? "/proxy/m3u8" : "/proxy/ts";

  if (allowSign) {
    return await buildSignedProxyUrl(workerOrigin, endpoint, abs, rawReferer, rawOrigin, env);
  }
  const refQs = rawReferer ? `&referer=${encodeURIComponent(rawReferer)}` : "";
  const origQs = rawOrigin ? `&origin=${encodeURIComponent(rawOrigin)}` : "";
  return `${workerOrigin}${endpoint}?url=${encodeURIComponent(abs)}${refQs}${origQs}`;
}

async function handleM3u8Proxy(request, url, env = null) {
  const targetUrl = url.searchParams.get("url") || "";
  const rawReferer = url.searchParams.get("referer") || "";
  const rawOrigin = url.searchParams.get("origin") || "";
  const exp = url.searchParams.get("exp") || "";
  const sig = url.searchParams.get("sig") || "";

  const auth = await isAuthorizedProxyRequest("/proxy/m3u8", targetUrl, rawReferer, rawOrigin, exp, sig, env);
  if (isProxyRequestRateLimited(request, auth)) {
    return rateLimitResponse();
  }
  if (!auth.authorized) {
    return jsonResponse({ error: "Missing or unauthorized url parameter" }, 400);
  }

  const effectiveReferer = rawReferer || "https://google.com/";
  const upstreamHeaders = buildChrome133Headers(effectiveReferer, rawOrigin);

  try {
    const { response, finalUrl } = await fetchWithChrome403Retry(targetUrl, upstreamHeaders, 6000, auth.resolverSigned);
    if (!response.ok) {
      return new Response(response.body, { status: response.status, headers: corsHeaders() });
    }

    const playlist = await response.text();
    const playlistBaseUrl = finalUrl || targetUrl;

    const lines = playlist.split("\n");
    let expectVariantOnNextLine = false;

    const rewrittenLines = await Promise.all(lines.map(async line => {
      const trimmed = line.trim();
      if (!trimmed) return line;

      if (trimmed.startsWith("#")) {
        if (trimmed.startsWith("#EXT-X-STREAM-INF")) {
          expectVariantOnNextLine = true;
        }
        // #EXT-X-MEDIA (TYPE=AUDIO / SUBTITLES) and #EXT-X-I-FRAME-STREAM-INF point to child playlists
        const isChildPlaylistTag =
          trimmed.startsWith("#EXT-X-MEDIA") ||
          trimmed.startsWith("#EXT-X-I-FRAME-STREAM-INF");

        return await replaceAsync(line, /URI="([^"]+)"/gi, async (match, uriVal) => {
          const proxied = await rewriteUriHelper(
            uriVal,
            playlistBaseUrl,
            url.origin,
            rawReferer,
            rawOrigin,
            isChildPlaylistTag,
            auth.resolverSigned,
            env
          );
          return `URI="${proxied}"`;
        });
      }

      const forceM3u8 = expectVariantOnNextLine;
      expectVariantOnNextLine = false;
      return await rewriteUriHelper(trimmed, playlistBaseUrl, url.origin, rawReferer, rawOrigin, forceM3u8, auth.resolverSigned, env);
    }));

    const rewrittenPlaylist = rewrittenLines.join("\n");

    return new Response(rewrittenPlaylist, {
      status: 200,
      headers: {
        ...corsHeaders(),
        "Content-Type": "application/vnd.apple.mpegurl",
        "Cache-Control": "public, max-age=300"
      }
    });
  } catch (err) {
    const code = /blocked private|unauthorized destination/i.test(err.message || "") ? 403 : 502;
    return jsonResponse({ error: "M3U8 proxy failed", detail: err.message }, code);
  }
}

async function handleSegmentProxy(request, url, env = null) {
  const targetUrl = url.searchParams.get("url") || "";
  const rawReferer = url.searchParams.get("referer") || "";
  const rawOrigin = url.searchParams.get("origin") || "";
  const exp = url.searchParams.get("exp") || "";
  const sig = url.searchParams.get("sig") || "";

  const auth = await isAuthorizedProxyRequest("/proxy/ts", targetUrl, rawReferer, rawOrigin, exp, sig, env);
  if (isProxyRequestRateLimited(request, auth)) {
    return rateLimitResponse();
  }
  if (!auth.authorized) {
    return jsonResponse({ error: "Missing or unauthorized url parameter" }, 400);
  }

  const effectiveReferer = rawReferer || "https://google.com/";
  const headers = buildChrome133Headers(effectiveReferer, rawOrigin);

  const range = request.headers.get("Range");
  if (range) headers["Range"] = range;

  try {
    const { response: res } = await fetchWithChrome403Retry(targetUrl, headers, 8000, auth.resolverSigned);
    const responseHeaders = new Headers(res.headers);
    Object.entries(corsHeaders()).forEach(([k, v]) => responseHeaders.set(k, v));
    responseHeaders.set("Cache-Control", "public, max-age=86400"); // Segments are immutable

    return new Response(res.body, {
      status: res.status,
      statusText: res.statusText,
      headers: responseHeaders
    });
  } catch (err) {
    return jsonResponse({ error: "Segment proxy failed", detail: err.message }, 502);
  }
}

// --- Search API -------------------------------------------------------------

async function handleSearch(request, url) {
  const q = url.searchParams.get("q") || "";
  if (!q) return jsonResponse({ results: [] });

  const tmdbUrl = `https://api.themoviedb.org/3/search/multi?api_key=${TMDB_API_KEY}&query=${encodeURIComponent(q)}&include_adult=true`;
  try {
    const res = await fetch(tmdbUrl);
    if (!res.ok) return jsonResponse({ results: [] });
    const data = await res.json();

    const results = (data.results || []).map(item => ({
      id: item.id.toString(),
      title: item.title || item.name || "",
      type: item.media_type === "tv" ? "tv" : "movie",
      year: (item.release_date || item.first_air_date || "").substring(0, 4),
      poster: item.poster_path ? `https://image.tmdb.org/t/p/w500${item.poster_path}` : null,
      overview: item.overview || ""
    }));

    return jsonResponse({ results });
  } catch (err) {
    return jsonResponse({ results: [], error: err.message });
  }
}

// --- TMDB / Metadata Helper ------------------------------------------------

async function getTmdbMediaDetails(tmdbId, type, env) {
  if (!tmdbId) return null;
  try {
    const mediaType = (type === "tv" || type === "series" || type === "anime") ? "tv" : "movie";
    const apiKey = (typeof env !== "undefined" && env?.TMDB_API_KEY) ? env.TMDB_API_KEY : TMDB_API_KEY;
    const res = await fetchWithTimeout(`https://api.themoviedb.org/3/${mediaType}/${tmdbId}?api_key=${apiKey}`, {}, 2500);
    if (res.ok) {
      const data = await res.json();
      const isAnimation = Array.isArray(data.genres) && data.genres.some(g => g.id === 16);
      return {
        originalLanguage: data.original_language || null,
        isAnimation: isAnimation
      };
    }
  } catch (_) {}
  return null;
}

async function getTmdbOriginalLanguage(tmdbId, type, env) {
  const d = await getTmdbMediaDetails(tmdbId, type, env);
  return d ? d.originalLanguage : null;
}

async function lookupMediaMetadata(title, type, year, env) {
  try {
    const query = encodeURIComponent(title.trim());
    const mediaType = (type === "tv" || type === "series" || type === "anime") ? "tv" : "movie";
    const apiKey = (typeof env !== "undefined" && env?.TMDB_API_KEY) ? env.TMDB_API_KEY : TMDB_API_KEY;
    const yearParam = year ? (mediaType === "tv" ? `&first_air_date_year=${year}` : `&year=${year}`) : "";
    const baseSearchUrl = `https://api.themoviedb.org/3/search/${mediaType}?api_key=${apiKey}&query=${query}`;

    let res = await fetchWithTimeout(`${baseSearchUrl}${yearParam}`, {}, 3500);
    if (!res.ok) return null;
    let data = await res.json();
    if ((!data.results || data.results.length === 0) && yearParam) {
      res = await fetchWithTimeout(baseSearchUrl, {}, 3500);
      if (res.ok) data = await res.json();
    }
    const first = (type === "anime")
      ? (data.results || []).find(r => (r.genre_ids && r.genre_ids.includes(16)) || r.original_language === "ja")
      : data.results?.[0];
    if (first) {
      const tmdbId = first.id.toString();
      let imdbId = "";

      try {
        const extUrl = `https://api.themoviedb.org/3/${mediaType}/${tmdbId}/external_ids?api_key=${apiKey}`;
        const extRes = await fetchWithTimeout(extUrl, {}, 2500);
        if (extRes.ok) {
          const extData = await extRes.json();
          imdbId = extData.imdb_id || "";
        }
      } catch (_) {}

      return {
        tmdbId: tmdbId,
        imdbId: imdbId,
        title: first.title || first.name || title,
        year: (first.release_date || first.first_air_date || "").substring(0, 4),
        originalLanguage: first.original_language || null,
        genreIds: first.genre_ids || []
      };
    }
  } catch (_) {}
  return null;
}


// --- Episode Metadata Resolvers --------------------------------------------

async function handleEpisodes(request, url) {
  const title = url.searchParams.get("title") || "";
  const romaji = url.searchParams.get("romaji") || "";
  const synonyms = (url.searchParams.get("synonyms") || "")
    .split("|")
    .map(s => s.trim())
    .filter(Boolean);

  const candidates = [title, romaji, ...synonyms].filter(Boolean);
  if (candidates.length === 0) {
    return jsonResponse({ success: false, episodes: [] }, 400);
  }

  const episodes = await resolveAdultAnimeEpisodes(candidates);
  return jsonResponse({
    success: true,
    title,
    count: episodes.length,
    episodes
  });
}

async function resolveAdultAnimeEpisodes(baseCandidates) {
  try {
    const candidates = [];
    for (const c of baseCandidates) {
      if (!c) continue;
      const clean = c.replace(/\s*\(Dub\)|\s*\(Sub\)|\s*\(TV\)|\s*\(Uncensored\)|\s*\(Raw\)/gi, "").trim();
      if (clean) candidates.push(clean);
      const alpha = clean.replace(/[^\w\s]/g, " ").replace(/\s+/g, " ").trim();
      if (alpha && alpha !== clean) candidates.push(alpha);
      const words = clean.split(/\s+/);
      if (words.length > 2) candidates.push(words.slice(0, 3).join(" "));
    }

    const uniqueCandidates = Array.from(new Set(candidates));

    for (const cand of uniqueCandidates) {
      if (!cand || cand.length < 2) continue;
      const searchUrl = `https://hentaimama.io/?s=${encodeURIComponent(cand)}`;
      const searchRes = await fetchWithTimeout(searchUrl, {
        headers: { "User-Agent": "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36" }
      }, 5000);

      if (!searchRes || !searchRes.ok) continue;
      const searchHtml = await searchRes.text();

      const tvLinks = Array.from(new Set(searchHtml.match(/https:\/\/hentaimama\.io\/tvshows\/[^"'\s]+/gi) || []));
      const showUrl = tvLinks.find(l => uniqueCandidates.some(c => isConfidentMatch(c, l.replace(/-/g, " ")))) || (tvLinks.length === 1 ? tvLinks[0] : null);

      if (showUrl) {
        const showRes = await fetchWithTimeout(showUrl, {
          headers: { "User-Agent": "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36" }
        }, 5000);
        if (showRes && showRes.ok) {
          const showHtml = await showRes.text();
          const items = [];
          const regex = /<a class="dt-se-item"[^>]*href="([^"]+)"[^>]*>([\s\S]*?)<\/a>/gi;
          let match;
          while ((match = regex.exec(showHtml)) !== null) {
            const epUrl = match[1];
            const inner = match[2];
            const imgMatch = inner.match(/<img[^>]+src="([^"]+)"/i);
            const numMatch = inner.match(/<b class="dt-se-num">[^<]*?(\d+)<\/b>/i) ||
                             epUrl.match(/episode-(\d+)/i) ||
                             inner.match(/alt="Episode\s*(\d+)"/i);
            const titleMatch = inner.match(/<span class="dt-se-title">([^<]+)<\/span>/i) ||
                               inner.match(/alt="([^"]+)"/i);

            const epNum = numMatch ? parseInt(numMatch[1], 10) : (items.length + 1);
            const thumbnail = imgMatch ? imgMatch[1] : null;
            const epTitle = (titleMatch && titleMatch[1].trim()) ? titleMatch[1].trim() : `Episode ${epNum}`;

            items.push({
              episode: epNum,
              title: epTitle,
              thumbnail: thumbnail,
              url: epUrl
            });
          }
          if (items.length > 0) {
            items.sort((a, b) => a.episode - b.episode);
            return items;
          }
        }
      }
    }
  } catch (e) {
    console.error("resolveAdultAnimeEpisodes error:", e);
  }
  return [];
}

// --- Utilities --------------------------------------------------------------

function hexToBytes(hex) {
  const bytes = new Uint8Array(hex.length / 2);
  for (let i = 0; i < hex.length; i += 2) {
    bytes[i / 2] = parseInt(hex.substr(i, 2), 16);
  }
  return bytes;
}

function bytesToBase64Url(bytes) {
  let binary = "";
  const len = bytes.byteLength;
  for (let i = 0; i < len; i++) {
    binary += String.fromCharCode(bytes[i]);
  }
  return btoa(binary)
    .replace(/\+/g, "-")
    .replace(/\//g, "_")
    .replace(/=+$/, "");
}

function corsHeaders() {
  return {
    "Access-Control-Allow-Origin": "*",
    "Access-Control-Allow-Methods": "GET, HEAD, POST, OPTIONS",
    "Access-Control-Allow-Headers": "*",
    "Access-Control-Max-Age": "86400"
  };
}

function handleCors() {
  return new Response(null, {
    status: 204,
    headers: corsHeaders()
  });
}

function jsonResponse(data, status = 200) {
  return new Response(JSON.stringify(data), {
    status,
    headers: {
      ...corsHeaders(),
      "Content-Type": "application/json; charset=utf-8"
    }
  });
}
