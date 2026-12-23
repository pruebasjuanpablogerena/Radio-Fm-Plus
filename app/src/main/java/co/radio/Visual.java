package co.radio;
import android.app.*;import android.content.*;import android.content.pm.PackageManager;import android.graphics.*;import android.media.audiofx.Visualizer;import android.view.*;import android.widget.Toast;
/* Animaciones que siguen el audio real de la emisora. Tocar la pantalla cambia de modo. */
class Visual extends View{
 static final String[]MODOS={"Barras","Espejo","Onda","Círculo","Partículas","Túnel","Aurora","Estrellas","Mandala","Montañas","Lluvia","Aleatorio","Inteligente"};
 static void mostrar(final Activity a){
  if(a.checkSelfPermission("android.permission.RECORD_AUDIO")!=PackageManager.PERMISSION_GRANTED){a.requestPermissions(new String[]{"android.permission.RECORD_AUDIO"},9);return;}
  if(ReproductorRadio.INSTANCE.getEmisoraActual()==null||Ecualizador.sesion==0){Toast.makeText(a,"Primero pon una emisora",0).show();return;}
  final Dialog d=new Dialog(a,android.R.style.Theme_Black_NoTitleBar_Fullscreen);final Visual v=new Visual(a);
  if(!v.iniciar(Ecualizador.sesion)){Toast.makeText(a,"Este celular no permitió leer el audio",1).show();return;}
  d.setContentView(v);d.setOnDismissListener(new DialogInterface.OnDismissListener(){public void onDismiss(DialogInterface x){v.parar();}});
  d.getWindow().addFlags(128);d.show();}
 Visualizer vz;byte[]onda;final float[]b=new float[48];float bajos,media,pulso,tono=.5f,giro;int modo,sel;
 long cambio,inicio;float energia,cambios,previo;int golpes;final float[][]hist=new float[28][48];long fila;final Paint p=new Paint(1);
 final float[][]pt=new float[140][5];int sig;
 Visual(Context c){super(c);sel=c.getSharedPreferences("p",0).getInt("vis",12);modo=sel<11?sel:0;cambio=inicio=System.currentTimeMillis();
  setOnClickListener(new OnClickListener(){public void onClick(View v){elegir((sel+1)%MODOS.length);}});
  setOnLongClickListener(new OnLongClickListener(){public boolean onLongClick(View v){new AlertDialog.Builder(getContext()).setTitle("Animación").setItems(MODOS,new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int i){elegir(i);}}).show();return true;}});}
 void elegir(int i){sel=i;if(i<11)modo=i;cambio=0;getContext().getSharedPreferences("p",0).edit().putInt("vis",i).apply();invalidate();}
 /* Aleatorio cambia cada 15 s. Inteligente mira los últimos segundos: ritmo, fuerza y variación del sonido. */
 void decidir(){long ahora=System.currentTimeMillis();if(sel<11||ahora-cambio<(cambio==0?0:sel==11?15000:12000))return;
  if(sel==11){modo=(modo+1+(int)(Math.random()*10))%11;}
  else{if(ahora-inicio<4000){return;}float seg=Math.max(1,(ahora-inicio)/1000f),ritmo=golpes/seg,fuerza=energia,varia=cambios;
   int[]grupo;
   if(varia>.07f&&ritmo<1.2f)grupo=new int[]{2,9};            /* voz: noticias, locución */
   else if(ritmo>1.8f&&fuerza>.4f)grupo=new int[]{4,7,5};     /* música muy movida */
   else if(fuerza<.3f||ritmo<.8f)grupo=new int[]{6,10,3};     /* música suave */
   else grupo=new int[]{0,8,1,3};
   int i=0;for(int k=0;k<grupo.length;k++)if(grupo[k]==modo)i=k+1;modo=grupo[i%grupo.length];golpes=0;inicio=ahora;}
  cambio=ahora;}
 boolean iniciar(int sesion){try{vz=new Visualizer(sesion);vz.setEnabled(false);vz.setCaptureSize(Visualizer.getCaptureSizeRange()[1]);
   vz.setDataCaptureListener(new Visualizer.OnDataCaptureListener(){
    public void onWaveFormDataCapture(Visualizer z,byte[]w,int r){onda=w.clone();}
    public void onFftDataCapture(Visualizer z,byte[]f,int r){analizar(f);}},Visualizer.getMaxCaptureRate(),true,true);
   vz.setEnabled(true);return true;}catch(Exception e){parar();return false;}}
 void parar(){if(vz!=null){try{vz.setEnabled(false);vz.release();}catch(Exception e){}vz=null;}}
 /* agrupa las frecuencias en 48 bandas, mide los graves (ritmo) y el centro del espectro (tono) */
 void analizar(byte[]f){int n=f.length/2;float total=0,pos=0,low=0;
  for(int i=0;i<48;i++){int a=(int)Math.pow(n*.7,i/48.0),z=Math.max(a+1,(int)Math.pow(n*.7,(i+1)/48.0));float m=0;
   for(int k=a;k<z&&k<n;k++)m=Math.max(m,(float)Math.hypot(f[2*k],f[2*k+1]));
   float v=Math.min(1,(float)(Math.log10(1+m)/2.1));b[i]=Math.max(v,b[i]*.82f);total+=v;pos+=v*i;if(i<8)low+=v/8;}
  float e=total/48;cambios=cambios*.95f+Math.abs(e-previo)*.05f;previo=e;energia=energia*.95f+e*.05f;
  if(System.currentTimeMillis()-fila>70){fila=System.currentTimeMillis();for(int i=27;i>0;i--)hist[i]=hist[i-1];hist[0]=b.clone();}
  if(total>.5f)tono+=(pos/total/47-tono)*.08f;
  if(low>media*1.18f&&low>.25f){if(pulso<.5f)golpes++;pulso=1;for(int i=0;i<10;i++){float[]q=pt[sig++%pt.length];double g=Math.random()*6.283;float s=(float)(.006+Math.random()*.02);
     q[0]=0;q[1]=0;q[2]=(float)Math.cos(g)*s;q[3]=(float)Math.sin(g)*s;q[4]=1;}}
  media=media*.9f+low*.1f;bajos=low;}
 int color(float x,int alfa){return Color.HSVToColor(alfa,new float[]{(tono*420+x*130)%360,.8f,1});}
 protected void onDraw(Canvas c){float w=getWidth(),h=getHeight(),cx=w/2,cy=h/2,m=Math.min(w,h);
  c.drawColor(Color.HSVToColor(new float[]{(tono*420+200)%360,.7f,.07f+.12f*pulso}));giro+=.4f+bajos*3;pulso*=.88f;decidir();
  p.setStyle(Paint.Style.FILL);p.setStrokeCap(Paint.Cap.ROUND);
  if(modo<2){float a=w/48;for(int i=0;i<48;i++){p.setColor(color(i/48f,255));float alto=b[i]*h*(modo==0?.7f:.38f)+4;float base=modo==0?h*.85f:cy;
     c.drawRoundRect(new RectF(i*a+2,base-alto,(i+1)*a-2,modo==0?base:base+alto),a/2,a/2,p);}}
  else if(modo==2&&onda!=null){p.setStyle(Paint.Style.STROKE);for(int k=0;k<3;k++){p.setColor(color(k*.35f,255-k*80));p.setStrokeWidth(m*.008f*(k+1));Path path=new Path();
     for(int i=0;i<200;i++){float y=cy+((onda[i*(onda.length-1)/199]&255)-128)/128f*h*.3f*(1+k*.35f);if(i==0)path.moveTo(0,y);else path.lineTo(i*w/199,y);}c.drawPath(path,p);}}
  else if(modo==3){float r=m*(.2f+.07f*pulso);p.setColor(color(0,90));c.drawCircle(cx,cy,r*.85f,p);p.setStrokeWidth(m*.012f);
    for(int i=0;i<96;i++){int k=i<48?i:95-i;double g=i*6.283/96+giro*.01;float l=r+b[k]*m*.25f;p.setColor(color(k/48f,255));
     c.drawLine(cx+(float)Math.cos(g)*r,cy+(float)Math.sin(g)*r,cx+(float)Math.cos(g)*l,cy+(float)Math.sin(g)*l,p);}}
  else if(modo==4){for(float[]q:pt){if(q[4]<=0)continue;q[0]+=q[2]*(1+bajos);q[1]+=q[3]*(1+bajos);q[4]-=.015f;p.setColor(color((float)Math.hypot(q[0],q[1]),(int)(255*Math.max(0,q[4]))));c.drawCircle(cx+q[0]*m,cy+q[1]*m,m*.018f*q[4],p);}
    p.setColor(color(.5f,180));c.drawCircle(cx,cy,m*(.06f+.12f*bajos),p);}
  else if(modo==5){p.setStyle(Paint.Style.STROKE);for(int k=0;k<12;k++){float f=((k+giro*.04f)%12)/12;float r=m*.75f*f*(1+b[k*3]*.35f);p.setStrokeWidth(2+f*m*.02f);p.setColor(color(k/12f,(int)(255*(1-f*.6f))));
     Path path=new Path();for(int i=0;i<=6;i++){double g=i*1.0472+giro*.012*(k%2==0?1:-1);float x=cx+(float)Math.cos(g)*r,y=cy+(float)Math.sin(g)*r;if(i==0)path.moveTo(x,y);else path.lineTo(x,y);}c.drawPath(path,p);}}
  else if(modo==6){p.setStyle(Paint.Style.STROKE);for(int k=0;k<7;k++){Path path=new Path();p.setStrokeWidth(m*(.03f+b[k*6]*.09f));p.setColor(color(k/7f,70));
     for(int i=0;i<=40;i++){float x=i*w/40;float y=h*(.2f+k*.1f)+(float)Math.sin(i*.22f+giro*.025f+k)*h*(.03f+b[k*6]*.1f);if(i==0)path.moveTo(x,y);else path.lineTo(x,y);}c.drawPath(path,p);}}
  else if(modo==7){for(int i=0;i<180;i++){float f=((i*.0137f+giro*.004f)%1);double g=i*2.39996;float r=f*f*m*.85f;p.setStrokeWidth(1+f*m*.012f);p.setColor(color((i%48)/48f,(int)(255*Math.min(1,f*2))));
     float largo=r*(.03f+bajos*.2f);c.drawLine(cx+(float)Math.cos(g)*r,cy+(float)Math.sin(g)*r,cx+(float)Math.cos(g)*(r+largo),cy+(float)Math.sin(g)*(r+largo),p);}}
  else if(modo==8){for(int k=0;k<12;k++){c.save();c.rotate(k*30+giro*.3f,cx,cy);for(int i=0;i<10;i++){float v=b[i*4];p.setColor(color(i/10f,190));c.drawCircle(cx+m*(.05f+i*.043f),cy+(float)Math.sin(giro*.03f+i)*m*.04f,m*.004f+v*m*.022f,p);}c.restore();}}
  else if(modo==9){p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(m*.005f);for(int k=27;k>=0;k--){Path path=new Path();float esc=1-k*.022f,base=h*.86f-k*h*.022f;p.setColor(color(k/28f,255-k*7));
     for(int i=0;i<48;i++){float x=cx+(i-23.5f)*w/48*esc,y=base-hist[k][i]*h*.2f*esc;if(i==0)path.moveTo(x,y);else path.lineTo(x,y);}c.drawPath(path,p);}}
  else if(modo==10){float a=w/48;for(int k=0;k<28;k++)for(int i=0;i<48;i++){float v=hist[k][i];if(v<.12f)continue;p.setColor(color(i/48f,(int)(255*v*(1-k/32f))));c.drawCircle(i*a+a/2,h*.14f+k*h*.027f,a*.55f*v,p);}}
  p.setStyle(Paint.Style.FILL);p.setColor(0x99ffffff);p.setTextSize(m*.038f);p.setTextAlign(Paint.Align.CENTER);
  c.drawText((sel>10?MODOS[sel]+": ":"")+MODOS[modo],cx,h*.93f,p);c.drawText("Toca para cambiar · mantén para elegir",cx,h*.96f,p);
  Emisora e=ReproductorRadio.INSTANCE.getEmisoraActual();if(e!=null){p.setColor(-1);p.setTextSize(m*.06f);c.drawText(e.getNombre(),cx,h*.09f,p);}
  postInvalidateOnAnimation();}
}
