package uz.shoxos.launcher;
import android.app.Activity;
import android.content.*;
import android.content.pm.*;
import android.content.res.ColorStateList;
import android.graphics.*;
import android.graphics.drawable.*;
import android.os.*;
import android.provider.Settings;
import android.text.*;
import android.view.*;
import android.widget.*;
import android.util.LruCache;
import java.util.*;
import java.util.concurrent.*;

public final class HomeActivity extends Activity {
 private static final int HOME=0,LIBRARY=1,CONTROLS=2,SETTINGS=3;
 private final Handler main=new Handler(Looper.getMainLooper());
 private final ExecutorService worker=Executors.newSingleThreadExecutor();
 private final ArrayList<App> apps=new ArrayList<>();
 private final LruCache<String,Bitmap> icons=new LruCache<String,Bitmap>(1024*1024){protected int sizeOf(String k,Bitmap b){return b.getAllocationByteCount();}};
 private LinearLayout root;
 private AppsAdapter adapter;
 private EditText search;
 private boolean light,destroyed,loading,reloadPending,registered;
 private int screen=HOME;
 private static final class App {
  final ComponentName component; final String label,searchKey; final ResolveInfo info;
  App(ResolveInfo r,String title){info=r;component=new ComponentName(r.activityInfo.packageName,r.activityInfo.name);label=title;searchKey=(label+" "+component.getPackageName()).toLowerCase(Locale.ROOT);}
 }
 private final BroadcastReceiver packages=new BroadcastReceiver(){public void onReceive(Context c,Intent i){icons.evictAll();refreshApps();}};
 @Override public void onCreate(Bundle state){super.onCreate(state);light=getPreferences(MODE_PRIVATE).getBoolean("light",false);IntentFilter f=new IntentFilter();f.addAction(Intent.ACTION_PACKAGE_ADDED);f.addAction(Intent.ACTION_PACKAGE_REMOVED);f.addAction(Intent.ACTION_PACKAGE_CHANGED);f.addAction(Intent.ACTION_PACKAGE_REPLACED);f.addDataScheme("package");registerReceiver(packages,f);registered=true;showHome();refreshApps();}
 @Override protected void onNewIntent(Intent i){super.onNewIntent(i);if(screen!=HOME)showHome();}
 @Override protected void onDestroy(){destroyed=true;if(registered)unregisterReceiver(packages);worker.shutdownNow();main.removeCallbacksAndMessages(null);icons.evictAll();super.onDestroy();}
 @Override public void onTrimMemory(int level){super.onTrimMemory(level);if(level>=TRIM_MEMORY_RUNNING_LOW)icons.evictAll();}
 @Override public void onLowMemory(){super.onLowMemory();icons.evictAll();}
 private void refreshApps(){if(destroyed)return;if(loading){reloadPending=true;return;}loading=true;worker.execute(()->{ArrayList<App> result=new ArrayList<>();try{PackageManager pm=getPackageManager();Intent q=new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);for(ResolveInfo r:pm.queryIntentActivities(q,0)){if(r.activityInfo==null||getPackageName().equals(r.activityInfo.packageName))continue;CharSequence l=r.loadLabel(pm);result.add(new App(r,l==null?r.activityInfo.packageName:l.toString()));}Collections.sort(result,(a,b)->a.label.compareToIgnoreCase(b.label));}catch(RuntimeException ignored){}main.post(()->{if(destroyed)return;apps.clear();apps.addAll(result);loading=false;updateGrid();if(reloadPending){reloadPending=false;refreshApps();}});});}
 private int dp(float n){return (int)(n*getResources().getDisplayMetrics().density+.5f);}
 private int ink(){return light?0xff16182d:0xfff7f8ff;}
 private int sub(){return light?0xff494b65:0xffd1d5ed;}
 private int panel(){return light?0xffe7eafa:0xff30385e;}
 private GradientDrawable shape(int c,int r){GradientDrawable g=new GradientDrawable();g.setColor(c);g.setCornerRadius(dp(r));return g;}
 private Drawable ripple(int c,int r){return new RippleDrawable(ColorStateList.valueOf(light?0x22000000:0x33ffffff),shape(c,r),null);}
 private TextView label(String s,int sp,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(sp);t.setTextColor(ink());t.setIncludeFontPadding(false);if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);return t;}
 private LinearLayout col(){LinearLayout v=new LinearLayout(this);v.setOrientation(LinearLayout.VERTICAL);return v;}
 private LinearLayout row(){LinearLayout v=new LinearLayout(this);v.setOrientation(LinearLayout.HORIZONTAL);v.setGravity(Gravity.CENTER_VERTICAL);return v;}
 private void add(LinearLayout p,View v,int h){p.addView(v,new LinearLayout.LayoutParams(-1,h<0?h:dp(h)));}
 private void gap(LinearLayout p,int h){p.addView(new View(this),new LinearLayout.LayoutParams(1,dp(h)));}
 private TextView button(String s,Runnable a){TextView b=label(s,14,true);b.setGravity(Gravity.CENTER);b.setPadding(dp(9),dp(8),dp(9),dp(8));b.setMinHeight(dp(44));b.setBackground(ripple(panel(),16));b.setOnClickListener(v->a.run());return b;}
 private void base(int target){screen=target;adapter=null;search=null;root=col();root.setPadding(dp(12),dp(8),dp(12),dp(10));root.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR,light?new int[]{0xffdce7ff,0xffbfb5ef,0xffedf2ff}:new int[]{0xff131a36,0xff31356f,0xff16254b}));setContentView(root);getWindow().setStatusBarColor(light?0xffdce7ff:0xff131a36);getWindow().setNavigationBarColor(light?0xffdce7ff:0xff131a36);getWindow().getDecorView().setSystemUiVisibility(light?View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR:0);}
 private void heading(String title){LinearLayout t=row();t.addView(label(title,24,true),new LinearLayout.LayoutParams(0,-2,1));t.addView(button("Bosh ekran",this::showHome));add(root,t,-2);gap(root,10);}
 private void showHome(){base(HOME);LinearLayout t=row();t.addView(label("SHOX OS",13,true),new LinearLayout.LayoutParams(0,-2,1));t.addView(button("Boshqaruv",this::showControls));add(root,t,-2);gap(root,8);
 LinearLayout clock=col();clock.setPadding(dp(14),dp(10),dp(14),dp(10));clock.setBackground(shape(panel(),22));TextClock time=new TextClock(this);time.setFormat12Hour("HH:mm");time.setFormat24Hour("HH:mm");time.setTextSize(34);time.setTextColor(ink());time.setTypeface(Typeface.DEFAULT,Typeface.BOLD);time.setIncludeFontPadding(false);clock.addView(time);TextClock date=new TextClock(this);date.setFormat12Hour("EEEE, dd MMMM");date.setFormat24Hour("EEEE, dd MMMM");date.setTextSize(13);date.setTextColor(sub());clock.addView(date);add(root,clock,-2);gap(root,8);attachGrid();add(root,button("Qidirish · Ilovalar",this::showLibrary),44);gap(root,8);
 LinearLayout dock=row();dock.setBackground(shape(panel(),23));dock.setPadding(dp(4),dp(5),dp(4),dp(5));dock(dock,"Telefon","☎",0xff20ae64,()->open(new Intent(Intent.ACTION_DIAL)));dock(dock,"Xabar","✉",0xff35b86b,()->open(new Intent(Intent.ACTION_SENDTO,android.net.Uri.parse("smsto:"))));dock(dock,"Kamera","◉",0xff6c7487,()->open(new Intent(android.provider.MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)));dock(dock,"Sozlama","⚙",0xff697797,this::showSettings);add(root,dock,68);}
 private void dock(LinearLayout r,String name,String glyph,int c,Runnable a){LinearLayout item=col();item.setGravity(Gravity.CENTER);TextView i=label(glyph,26,true);i.setTextColor(Color.WHITE);i.setGravity(Gravity.CENTER);i.setBackground(ripple(c,13));item.addView(i,new LinearLayout.LayoutParams(dp(42),dp(42)));TextView t=label(name,10,false);t.setGravity(Gravity.CENTER);item.addView(t);r.addView(item,new LinearLayout.LayoutParams(0,-1,1));item.setContentDescription(name);item.setOnClickListener(v->a.run());}
 private void attachGrid(){GridView grid=new GridView(this);grid.setNumColumns(4);grid.setStretchMode(GridView.STRETCH_COLUMN_WIDTH);grid.setVerticalSpacing(dp(3));grid.setHorizontalSpacing(dp(2));grid.setClipToPadding(false);grid.setSelector(android.R.color.transparent);grid.setOverScrollMode(View.OVER_SCROLL_NEVER);adapter=new AppsAdapter();grid.setAdapter(adapter);grid.setOnItemClickListener((p,v,pos,id)->launch(adapter.getItem(pos)));root.addView(grid,new LinearLayout.LayoutParams(-1,0,1));updateGrid();}
 private void updateGrid(){if(adapter==null)return;String q=search==null?"":search.getText().toString().trim().toLowerCase(Locale.ROOT);ArrayList<App> visible=new ArrayList<>();for(App a:apps){if(a.searchKey.contains(q)){visible.add(a);if(screen==HOME&&visible.size()==16)break;}}adapter.update(visible);}
 private Bitmap icon(App a){String k=a.component.flattenToString();Bitmap b=icons.get(k);if(b!=null)return b;int size=dp(48);try{Drawable d=a.info.loadIcon(getPackageManager());if(d==null)return null;b=Bitmap.createBitmap(size,size,Bitmap.Config.ARGB_8888);Canvas c=new Canvas(b);Rect prev=new Rect(d.getBounds());d.setBounds(0,0,size,size);d.draw(c);d.setBounds(prev);icons.put(k,b);return b;}catch(RuntimeException e){return null;}}
 private final class AppsAdapter extends BaseAdapter{private List<App> data=Collections.emptyList();void update(List<App> x){data=x;notifyDataSetChanged();}public int getCount(){return data.size();}public App getItem(int i){return data.get(i);}public long getItemId(int i){return i;}public View getView(int pos,View old,ViewGroup parent){Tile t=old instanceof Tile?(Tile)old:new Tile();App a=getItem(pos);t.title.setText(a.label);t.image.setImageBitmap(icon(a));t.setContentDescription(a.label);return t;}}
 private final class Tile extends LinearLayout{final ImageView image;final TextView title;Tile(){super(HomeActivity.this);setOrientation(VERTICAL);setGravity(Gravity.CENTER);setPadding(dp(2),dp(3),dp(2),dp(3));setLayoutParams(new AbsListView.LayoutParams(-1,dp(72)));image=new ImageView(HomeActivity.this);image.setScaleType(ImageView.ScaleType.FIT_CENTER);image.setPadding(dp(2),dp(2),dp(2),dp(2));image.setBackground(shape(panel(),13));addView(image,new LinearLayout.LayoutParams(dp(48),dp(48)));title=label("",11,false);title.setSingleLine(true);title.setEllipsize(TextUtils.TruncateAt.END);title.setGravity(Gravity.CENTER);addView(title,new LinearLayout.LayoutParams(-1,dp(18)));}}
 private void launch(App a){open(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setComponent(a.component).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED));}
 private void open(Intent i){try{startActivity(i);}catch(ActivityNotFoundException|SecurityException e){Toast.makeText(this,"Bu amal mavjud emas",Toast.LENGTH_SHORT).show();}}
 private void showLibrary(){base(LIBRARY);heading("Ilovalar");search=new EditText(this);search.setSingleLine(true);search.setHint("Ilovalarni qidirish");search.setTextColor(ink());search.setHintTextColor(sub());search.setTextSize(15);search.setPadding(dp(12),0,dp(12),0);search.setBackground(shape(panel(),15));add(root,search,46);gap(root,6);attachGrid();search.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence s,int start,int count,int after){}public void onTextChanged(CharSequence s,int start,int before,int count){updateGrid();}public void afterTextChanged(Editable e){}});root.setFocusableInTouchMode(true);root.requestFocus();}
 private LinearLayout scrollContent(){ScrollView s=new ScrollView(this);LinearLayout c=col();s.addView(c);root.addView(s,new LinearLayout.LayoutParams(-1,0,1));return c;}
 private void shortcut(LinearLayout p,String l,String a){add(p,button(l,()->open(new Intent(a))),48);gap(p,7);}
 private void pair(LinearLayout p,String a,String aa,String b,String bb){LinearLayout r=row();r.addView(button(a,()->open(new Intent(aa))),new LinearLayout.LayoutParams(0,dp(66),1));r.addView(new View(this),new LinearLayout.LayoutParams(dp(8),1));r.addView(button(b,()->open(new Intent(bb))),new LinearLayout.LayoutParams(0,dp(66),1));add(p,r,-2);gap(p,8);}
 private void toggleTheme(){light=!light;getPreferences(MODE_PRIVATE).edit().putBoolean("light",light).apply();if(screen==SETTINGS)showSettings();else showControls();}
 private void showControls(){base(CONTROLS);heading("Boshqaruv");LinearLayout c=scrollContent();TextView n=label("Tizim sozlamalariga tezkor kirish",13,false);n.setTextColor(sub());add(c,n,-2);gap(c,10);pair(c,"Wi-Fi",Settings.ACTION_WIFI_SETTINGS,"Bluetooth",Settings.ACTION_BLUETOOTH_SETTINGS);pair(c,"Mobil tarmoq",Settings.ACTION_WIRELESS_SETTINGS,"Ovoz",Settings.ACTION_SOUND_SETTINGS);pair(c,"Yorqinlik",Settings.ACTION_DISPLAY_SETTINGS,"Batareya",Settings.ACTION_BATTERY_SAVER_SETTINGS);add(c,button(light?"Tungi rejim":"Kunduzgi rejim",this::toggleTheme),48);}
 private void showSettings(){base(SETTINGS);heading("Sozlamalar");LinearLayout c=scrollContent();add(c,label("Shox OS · 0.2 Alpha",18,true),-2);gap(c,10);add(c,button(light?"Tungi rejim":"Kunduzgi rejim",this::toggleTheme),48);gap(c,7);shortcut(c,"Tarmoq",Settings.ACTION_WIRELESS_SETTINGS);shortcut(c,"Ilovalar",Settings.ACTION_APPLICATION_SETTINGS);shortcut(c,"Standart bosh ekran",Settings.ACTION_HOME_SETTINGS);shortcut(c,"Telefon haqida",Settings.ACTION_DEVICE_INFO_SETTINGS);shortcut(c,"Android sozlamalari",Settings.ACTION_SETTINGS);}
 @Override public void onBackPressed(){if(screen!=HOME)showHome();}
}
