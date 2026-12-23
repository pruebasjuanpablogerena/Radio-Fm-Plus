package co.radio;
import android.content.*;import android.media.MediaMetadata;import android.media.session.*;import android.view.KeyEvent;import android.widget.Toast;
import java.util.*;
/* Botones del intercomunicador, audífonos y carro: un toque pone o detiene la última emisora; siguiente y anterior recorren las favoritas. */
public class Botones extends BroadcastReceiver{
 static MediaSession sesion;static Context app;static List<String[]>todas;
 public void onReceive(Context c,Intent i){iniciar(c);tecla((KeyEvent)i.getParcelableExtra(Intent.EXTRA_KEY_EVENT));}
 static void iniciar(Context c){if(sesion!=null)return;app=c.getApplicationContext();sesion=new MediaSession(app,"RadioCO");
  sesion.setFlags(MediaSession.FLAG_HANDLES_MEDIA_BUTTONS|MediaSession.FLAG_HANDLES_TRANSPORT_CONTROLS);
  sesion.setCallback(new MediaSession.Callback(){
   public boolean onMediaButtonEvent(Intent i){tecla((KeyEvent)i.getParcelableExtra(Intent.EXTRA_KEY_EVENT));return true;}
   public void onPlay(){ultima();}public void onPause(){ReproductorRadio.INSTANCE.detener();}public void onStop(){ReproductorRadio.INSTANCE.detener();}
   public void onSkipToNext(){saltar(1);}public void onSkipToPrevious(){saltar(-1);}});
  sesion.setMediaButtonReceiver(android.app.PendingIntent.getBroadcast(app,0,new Intent(Intent.ACTION_MEDIA_BUTTON).setClass(app,Botones.class),0x02000000|0x08000000));
  ReproductorRadio.INSTANCE.observar(new kotlin.jvm.functions.Function0<kotlin.Unit>(){public kotlin.Unit invoke(){estado();return kotlin.Unit.INSTANCE;}});
  estado();sesion.setActive(true);}
 static void estado(){Emisora e=ReproductorRadio.INSTANCE.getEmisoraActual();
  sesion.setPlaybackState(new PlaybackState.Builder().setActions(PlaybackState.ACTION_PLAY|PlaybackState.ACTION_PAUSE|PlaybackState.ACTION_PLAY_PAUSE|PlaybackState.ACTION_STOP|PlaybackState.ACTION_SKIP_TO_NEXT|PlaybackState.ACTION_SKIP_TO_PREVIOUS)
   .setState(e==null?PlaybackState.STATE_PAUSED:PlaybackState.STATE_PLAYING,0,1).build());
  if(e!=null)sesion.setMetadata(new MediaMetadata.Builder().putString(MediaMetadata.METADATA_KEY_TITLE,e.getNombre()).putString(MediaMetadata.METADATA_KEY_ARTIST,"Radio Fm Plus").build());}
 static void tecla(KeyEvent k){if(k==null||k.getAction()!=KeyEvent.ACTION_DOWN||k.getRepeatCount()>0)return;boolean suena=ReproductorRadio.INSTANCE.getEmisoraActual()!=null;
  switch(k.getKeyCode()){
   case KeyEvent.KEYCODE_HEADSETHOOK:case KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE:if(suena)ReproductorRadio.INSTANCE.detener();else ultima();break;
   case KeyEvent.KEYCODE_MEDIA_PLAY:if(!suena)ultima();break;
   case KeyEvent.KEYCODE_MEDIA_PAUSE:case KeyEvent.KEYCODE_MEDIA_STOP:ReproductorRadio.INSTANCE.detener();break;
   case KeyEvent.KEYCODE_MEDIA_NEXT:case KeyEvent.KEYCODE_MEDIA_FAST_FORWARD:saltar(1);break;
   case KeyEvent.KEYCODE_MEDIA_PREVIOUS:case KeyEvent.KEYCODE_MEDIA_REWIND:saltar(-1);break;}}
 static List<String[]>lista(){if(todas==null){List<String[]>l=new ArrayList<String[]>();try{Scanner s=new Scanner(app.getAssets().open("emisoras.json"),"UTF-8").useDelimiter("\\A");org.json.JSONArray j=new org.json.JSONArray(s.next());s.close();
     for(int i=0;i<j.length();i++){org.json.JSONObject o=j.getJSONObject(i);l.add(new String[]{o.optString("d"),o.optString("n"),o.optString("i"),o.optString("s"),o.optString("w"),o.optBoolean("t")?"1":""});}todas=l;}catch(Exception e){return l;}}return todas;}
 static void poner(String[]s){app.getSharedPreferences("uso",0).edit().putString("last",s[3]).apply();ReproductorRadio.INSTANCE.reproducir(app,new Emisora(s[0],s[1],s[2],s[3],s[4],s[5].equals("1")));}
 static void ultima(){String u=app.getSharedPreferences("uso",0).getString("last","");for(String[]s:lista())if(s[3].equals(u)){poner(s);return;}saltar(1);}
 static void saltar(int paso){Set<String>fav=app.getSharedPreferences("p",0).getStringSet("fav",new HashSet<String>());List<String[]>f=new ArrayList<String[]>();for(String[]s:lista())if(fav.contains(s[3]))f.add(s);
  if(f.isEmpty()){Toast.makeText(app,"Marca emisoras favoritas para cambiar con los botones",1).show();return;}
  Collections.sort(f,new Comparator<String[]>(){public int compare(String[]a,String[]b){return Main.norm(a[1]).compareTo(Main.norm(b[1]));}});
  String u=app.getSharedPreferences("uso",0).getString("last","");int i=-1;for(int k=0;k<f.size();k++)if(f.get(k)[3].equals(u))i=k;
  int n=f.size(),j=i<0?(paso>0?0:n-1):((i+paso)%n+n)%n;poner(f.get(j));}
}
