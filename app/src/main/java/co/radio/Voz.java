package co.radio;
import android.app.AlertDialog;import android.content.Intent;import android.media.AudioManager;import android.speech.tts.TextToSpeech;import android.widget.Toast;
import java.util.*;import java.util.regex.*;
/* Entiende órdenes en lenguaje corriente, sin enviar nada a otros servicios, y responde hablando. */
class Voz{
 static TextToSpeech tts;static boolean lista;static String pendiente;
 static void decir(final Main a,String t){Toast.makeText(a,t,1).show();pendiente=t;
  if(tts==null)tts=new TextToSpeech(a.getApplicationContext(),new TextToSpeech.OnInitListener(){public void onInit(int s){if(s==0){lista=true;tts.setLanguage(new Locale("es","CO"));tts.speak(pendiente,0,null,"r");}}});
  else if(lista)tts.speak(t,0,null,"r");}
 static boolean hay(String o,String re){return Pattern.compile("\\b("+re+")\\b").matcher(o).find();}
 static final String[][]GENEROS={{"salsa","salsa","el sol","tropicana"},{"vallenatos?","vallenat","olimpica"},{"noticias|informativ\\w*","noticias","blu radio","caracol","w radio","la fm"},{"deportes?|futbol","deport","antena 2","as radio"},
  {"cristian\\w*|religios\\w*","cristian","minuto de dios","bbn"},{"popular|despecho|ranchera\\w*","popular","candela","despecho","ranchera"},{"reggaeton|urbana","reggaeton","la mega","la kalle"},{"romantic\\w*|baladas?","romantic","besame","amor"},{"rock","rock","radioacktiva"},{"tropical|bailar|fiesta","tropical","tropicana","rumba"}};
 static void orden(Main a,String dicho){String o=Main.norm(dicho).trim();AudioManager au=(AudioManager)a.getSystemService("audio");Emisora e=ReproductorRadio.INSTANCE.getEmisoraActual();
  if(hay(o,"ayuda|que puedes hacer|comandos")){new AlertDialog.Builder(a).setTitle("Puedes decir").setMessage("Pon Blu Radio · Pon salsa · Emisoras de Cali · Siguiente · Anterior · Sorpréndeme · La última · Pon mis favoritas · Agrega a favoritas · Sube / baja el volumen · Silencio · Apaga en 20 minutos · Más bajos · Modo oscuro · Muestra animaciones · ¿Qué está sonando?").setPositiveButton("Listo",null).show();return;}
  if(hay(o,"que (esta sonando|suena|emisora es|estoy escuchando)")){decir(a,e==null?"No hay ninguna emisora sonando":"Estás escuchando "+e.getNombre());return;}
  if(hay(o,"volumen|duro|mas alto|mas bajito|silencio|silencia")){int dir=hay(o,"silencio|silencia")?-100:hay(o,"baja|bajale|menos|bajito")?-1:hay(o,"activa|quita el silencio")?100:1;
    for(int i=0;i<(hay(o,"mucho|bastante")?4:2);i++)au.adjustStreamVolume(3,dir,1);return;}
  if(hay(o,"apaga\\w*|temporizador|duerme\\w*")&&hay(o,"en|dentro|minutos?|hora")){Matcher m=Pattern.compile("\\d+").matcher(o);int min=hay(o,"media hora")?30:hay(o,"una hora")?60:m.find()?Integer.parseInt(m.group())*(hay(o,"horas?")?60:1):0;
    if(min>0){Main.timer.removeCallbacks(Main.off);Main.timer.postDelayed(Main.off,min*60000L);decir(a,"Apagaré la radio en "+min+" minutos");return;}}
  if(hay(o,"cancela\\w* (el )?(temporizador|apagado)")){Main.timer.removeCallbacks(Main.off);decir(a,"Apagado cancelado");return;}
  if(o.matches("(deten\\w*|para|parar|pausa\\w*|apaga\\w*|stop|callate)( la)?( radio| musica| emisora)?")){ReproductorRadio.INSTANCE.detener();return;}
  if(hay(o,"agrega\\w*|anade|guarda\\w*|quita\\w*|elimina\\w*|me gusta")&&hay(o,"favorit\\w*|me gusta")){String[]s=a.last();if(s!=null){boolean quitar=hay(o,"quita\\w*|elimina\\w*");if(a.fav.contains(s[3])==quitar)a.toggle(s);decir(a,s[1]+(quitar?" salió de favoritas":" quedó en favoritas"));}return;}
  if(hay(o,"ecualizador|bajos|voz clara|sonido (plano|tropical|rock|normal)")){int k=hay(o,"bajos")?1:hay(o,"voz")?2:hay(o,"tropical")?3:hay(o,"rock")?4:hay(o,"plano|normal")?0:-1;
    if(k<0){Ecualizador.mostrar(a);return;}float[][]pre={{0,0,0,0,0,0,0,0,0,0},{7,6,5,3,1,0,0,0,0,0},{-4,-3,-1,1,3,4,4,2,0,-1},{5,4,3,0,-1,0,2,3,4,3},{5,4,2,0,-2,-1,2,4,5,5}};
    System.arraycopy(pre[k],0,Ecualizador.gan,0,10);Ecualizador.actualizar();Ecualizador.guardar(a);decir(a,"Ecualizador ajustado");return;}
  if(hay(o,"animacion\\w*|visualizador")){Visual.mostrar(a);return;}
  if(hay(o,"modo (oscuro|claro|automatico|noche|dia)")){a.pr().edit().putInt("tema",hay(o,"oscuro|noche")?2:hay(o,"claro|dia")?1:0).apply();a.recreate();return;}
  if(hay(o,"siguiente|proxima|cambia\\w*|otra|anterior|atras")){if(a.shown.isEmpty())return;String cur=a.current();int i=-1;for(int k=0;k<a.shown.size();k++)if(a.shown.get(k)[3].equals(cur))i=k;int n=a.shown.size(),j=((i+(hay(o,"anterior|atras")?-1:1))%n+n)%n;
    if(a.shown.get(j)[5].equals("D")){decir(a,"Abre primero una lista de emisoras");return;}a.play(a.shown.get(j));return;}
  if(hay(o,"ultima|la de antes|sigue escuchando|continua")){String[]s=a.last();if(s!=null)a.play(s);return;}
  if(hay(o,"favorit\\w*")){a.tab=2;a.dep=null;a.q.setText("");a.filter();if(!a.shown.isEmpty())a.play(a.shown.get(0));else decir(a,"Todavía no tienes favoritas");return;}
  if(hay(o,"sorprendeme|al azar|cualquiera|aleatori\\w*")){a.play(a.all.get(new Random().nextInt(a.all.size())));return;}
  for(String[]g:GENEROS)if(hay(o,g[0])){List<String[]>c=new ArrayList<String[]>();for(String[]s:a.all){if(a.bad.contains(s[3]))continue;for(int i=1;i<g.length;i++)if((" "+s[4]).contains(" "+g[i])){c.add(s);break;}}
    if(!c.isEmpty()){String[]s=c.get(new Random().nextInt(c.size()));a.play(s);decir(a,"Pongo "+s[1]);return;}}
  String b=o.replaceFirst("^(oye |por favor )?(pon(me|ga|game)?|reproduce|escuchar|quiero (escuchar|oir)|busca(me)?|sintoniza)\\b","").replaceFirst("^ *(la emisora|la radio|las emisoras|emisoras)( de | en )?","").replaceFirst(" por favor$","").trim();
  boolean soloLista=o.startsWith("emisoras")||o.startsWith("busca");a.q.setVisibility(0);a.q.setText(b);a.filter();
  if(b.length()==0||a.shown.isEmpty())decir(a,"No entendí. Di ayuda para ver los comandos");else if(soloLista)decir(a,"Encontré "+a.shown.size()+" emisoras");else{a.play(a.shown.get(0));decir(a,"Pongo "+a.shown.get(0)[1]);}}
}
