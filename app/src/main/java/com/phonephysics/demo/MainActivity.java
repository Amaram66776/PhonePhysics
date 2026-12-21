package com.phonephysics.demo;

import android.app.Activity;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.content.Intent;
import android.content.pm.ResolveInfo;
import android.content.pm.PackageManager;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.hardware.*;
import android.net.Uri;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import java.util.*;

public class MainActivity extends Activity implements SensorEventListener {
    static final String[] MODES={"Гравитация", "Землетрясение", "Невесомость", "Магнит", "Взрыв", "Вихрь", "Пружины", "Антигравитация", "Трещины", "Глитч", "Орбиты", "Фонтан", "Отталкивание", "Ветер", "Дождь иконок", "Маятник", "Рой", "Снег", "Звёзды", "Сканер", "Красный фильтр", "Пузырьки", "Матрица"};
    final Handler handler=new Handler(Looper.getMainLooper());
    final Random random=new Random();
    final ArrayList<Ball> balls=new ArrayList<>();
    SensorManager sensors;
    WindowManager wm;
    View effect, controls;
    WindowManager.LayoutParams controlParams;
    int mode=0, count=12, w,h;
    float strength=1, gx=0,gy=0, radius, bounce=.72f; boolean spin=true;
    boolean running=false, pending=false, magnet=false;
    float magnetX,magnetY;
    long last;
    final Runnable tick=new Runnable(){ public void run(){ if(!running)return; try { update(); } catch(RuntimeException e){ stop(); return; } handler.postDelayed(this,16); }};
    final Runnable expiry=()->stop();
    int dp(float x){return Math.round(x*getResources().getDisplayMetrics().density);}
    @Override public void onCreate(Bundle b){super.onCreate(b);wm=(WindowManager)getSystemService(WINDOW_SERVICE);sensors=(SensorManager)getSystemService(SENSOR_SERVICE);menu();}
    void menu(){
        ScrollView scroll=new ScrollView(this); LinearLayout l=new LinearLayout(this);l.setOrientation(1);l.setPadding(dp(20),dp(22),dp(20),dp(24));l.setBackgroundColor(0xff171825);scroll.addView(l);
        TextView title=new TextView(this);title.setText("Phone Physics 3.0");title.setTextColor(-1);title.setTextSize(30);l.addView(title);
        TextView info=new TextView(this);info.setText("Эффекты поверх рабочего стола. Иконки — копии. Остановить можно кнопкой сбоку или возвратом в приложение. Автостоп через 2 минуты.");info.setTextColor(0xffccccdd);l.addView(info);
        Spinner spinner=new Spinner(this);spinner.setAdapter(new ArrayAdapter<String>(this,android.R.layout.simple_spinner_dropdown_item,MODES));spinner.setSelection(mode);spinner.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener(){public void onItemSelected(AdapterView<?> p,View v,int pos,long id){mode=pos;}public void onNothingSelected(AdapterView<?> p){}});l.addView(spinner);
        TextView strengthLabel=new TextView(this);strengthLabel.setText("Сила эффекта");l.addView(strengthLabel);SeekBar power=new SeekBar(this);power.setMax(180);power.setProgress((int)(strength*100)-20);power.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar b,int v,boolean u){strength=(v+20)/100f;}public void onStartTrackingTouch(SeekBar b){}public void onStopTrackingTouch(SeekBar b){}});l.addView(power);
        TextView countLabel=new TextView(this);countLabel.setText("Количество иконок: "+count);l.addView(countLabel);SeekBar number=new SeekBar(this);number.setMax(16);number.setProgress(count-4);number.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar b,int v,boolean u){count=v+4;countLabel.setText("Количество иконок: "+count);}public void onStartTrackingTouch(SeekBar b){}public void onStopTrackingTouch(SeekBar b){}});l.addView(number);
        TextView bounceLabel=new TextView(this);bounceLabel.setText("Упругость столкновений");l.addView(bounceLabel);SeekBar elastic=new SeekBar(this);elastic.setMax(95);elastic.setProgress(72);elastic.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar b,int v,boolean u){bounce=v/100f;}public void onStartTrackingTouch(SeekBar b){}public void onStopTrackingTouch(SeekBar b){}});l.addView(elastic);CheckBox rotate=new CheckBox(this);rotate.setText("Вращение иконок");rotate.setChecked(spin);rotate.setOnCheckedChangeListener((b,v)->spin=v);l.addView(rotate);Button start=new Button(this);start.setText("Запустить на рабочем столе");start.setOnClickListener(v->{if(!Settings.canDrawOverlays(this)){pending=true;try{startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:"+getPackageName())));}catch(Exception e){pending=false;Toast.makeText(this,"Разрешение недоступно",Toast.LENGTH_LONG).show();}}else launch();});l.addView(start);
        Button stop=new Button(this);stop.setText("Вернуть всё обратно");stop.setOnClickListener(v->stop());l.addView(stop);setContentView(scroll);
    }
    @Override protected void onResume(){super.onResume();if(running)stop();if(pending){pending=false;if(Settings.canDrawOverlays(this))handler.post(()->launch());else Toast.makeText(this,"Нужно разрешение поверх других приложений",Toast.LENGTH_SHORT).show();}}
    @Override protected void onDestroy(){stop();super.onDestroy();}
    @Override public void onBackPressed(){stop();super.onBackPressed();}
    WindowManager.LayoutParams params(int width,int height,int flags){WindowManager.LayoutParams p=new WindowManager.LayoutParams(width,height,WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,flags,PixelFormat.TRANSLUCENT);p.gravity=Gravity.TOP|Gravity.LEFT;return p;}
    void launch(){
        stop();if(!Settings.canDrawOverlays(this))return;
        android.util.DisplayMetrics dm=new android.util.DisplayMetrics();wm.getDefaultDisplay().getMetrics(dm);w=dm.widthPixels;h=dm.heightPixels-dp(72);radius=dp(24);gx=0;gy=0;last=0;
        try{
            running=true;
            if(mode==8||mode==9||mode>=17){effect=new EffectView();WindowManager.LayoutParams ep=params(w,h,WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE);ep.alpha=.5f;wm.addView(effect,ep);}
            else {
                PackageManager pm=getPackageManager();Intent q=new Intent(Intent.ACTION_MAIN);q.addCategory(Intent.CATEGORY_LAUNCHER);HashSet<String> seen=new HashSet<>();
                for(ResolveInfo ri:pm.queryIntentActivities(q,0)){String pkg=ri.activityInfo.packageName;if(pkg.equals(getPackageName())||!seen.add(pkg))continue;Ball b=new Ball();b.x=radius+random.nextFloat()*Math.max(1,w-2*radius);b.y=radius+random.nextFloat()*Math.max(1,h/2f-radius);b.vx=random.nextFloat()*dp(160)-dp(80);b.vy=random.nextFloat()*dp(160)-dp(80);ImageView img=new ImageView(this);img.setImageDrawable(ri.loadIcon(pm));img.setContentDescription(ri.loadLabel(pm).toString());img.setScaleType(ImageView.ScaleType.FIT_CENTER);b.view=img;b.p=params((int)(radius*2),(int)(radius*2),WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL);b.p.x=(int)(b.x-radius);b.p.y=(int)(b.y-radius);img.setOnTouchListener((v,e)->drag(b,e));wm.addView(img,b.p);balls.add(b);if(balls.size()>=count)break;}
            }
            LinearLayout panel=new LinearLayout(this);panel.setOrientation(1);Button close=new Button(this);close.setText("✕ Стоп");close.setOnClickListener(v->stop());panel.addView(close);Button action=new Button(this);action.setText("↯");action.setContentDescription("Разбросать иконки");action.setOnClickListener(v->burst(w/2f,h/2f));panel.addView(action);controls=panel;controlParams=params(dp(94),WindowManager.LayoutParams.WRAP_CONTENT,WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL);controlParams.x=Math.max(0,w-dp(94));controlParams.y=dp(72);wm.addView(controls,controlParams);
            Sensor a=sensors.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);if(a!=null)sensors.registerListener(this,a,SensorManager.SENSOR_DELAY_GAME);
            handler.post(tick);handler.postDelayed(expiry,120000);Intent home=new Intent(Intent.ACTION_MAIN);home.addCategory(Intent.CATEGORY_HOME);startActivity(home);
        }catch(Exception e){stop();Toast.makeText(this,"Не удалось запустить эффект: "+e.getClass().getSimpleName(),Toast.LENGTH_LONG).show();}
    }
    void remove(View v){if(v!=null)try{wm.removeViewImmediate(v);}catch(Exception ignored){}}
    void stop(){running=false;handler.removeCallbacks(tick);handler.removeCallbacks(expiry);if(sensors!=null)sensors.unregisterListener(this);for(Ball b:balls)remove(b.view);balls.clear();remove(effect);remove(controls);effect=null;controls=null;magnet=false;}
    public void onAccuracyChanged(Sensor s,int a){}
    public void onSensorChanged(SensorEvent e){gx=-e.values[0];gy=e.values[1];}
    class Ball{ImageView view;WindowManager.LayoutParams p;float x,y,vx,vy,offsetX,offsetY,prevX,prevY;long touchTime;boolean held;}
    boolean drag(Ball b,MotionEvent e){float x=e.getRawX(),y=e.getRawY();long now=e.getEventTime();switch(e.getActionMasked()){
        case MotionEvent.ACTION_DOWN:b.held=true;b.offsetX=b.x-x;b.offsetY=b.y-y;b.prevX=x;b.prevY=y;b.touchTime=now;b.vx=b.vy=0;magnet=true;magnetX=b.x;magnetY=b.y;if(mode==4)burst(b.x,b.y);return true;
        case MotionEvent.ACTION_MOVE:float dt=Math.max(.008f,(now-b.touchTime)/1000f);b.vx=Math.max(-dp(1800),Math.min(dp(1800),(x-b.prevX)/dt));b.vy=Math.max(-dp(1800),Math.min(dp(1800),(y-b.prevY)/dt));b.x=x+b.offsetX;b.y=y+b.offsetY;b.prevX=x;b.prevY=y;b.touchTime=now;magnetX=b.x;magnetY=b.y;walls(b);return true;
        case MotionEvent.ACTION_UP:case MotionEvent.ACTION_CANCEL:b.held=false;magnet=false;if(now-b.touchTime>100||e.getActionMasked()==MotionEvent.ACTION_CANCEL)b.vx=b.vy=0;return true;
        default:return true;}}
    void burst(float x,float y){for(Ball b:balls){if(b.held)continue;float dx=b.x-x,dy=b.y-y,d=(float)Math.hypot(dx,dy);if(d<1){dx=1;d=1;}b.vx+=dx/d*dp(750)*strength;b.vy+=dy/d*dp(750)*strength;}}
    void walls(Ball b){if(b.x<radius){b.x=radius;b.vx=Math.abs(b.vx)*bounce;}if(b.x>w-radius){b.x=w-radius;b.vx=-Math.abs(b.vx)*bounce;}if(b.y<radius){b.y=radius;b.vy=Math.abs(b.vy)*bounce;}if(b.y>h-radius){b.y=h-radius;b.vy=-Math.abs(b.vy)*bounce;}}
    void update(){long now=System.nanoTime();float dt=last==0?.016f:Math.min(.035f,(now-last)/1e9f);last=now;if(effect!=null)effect.invalidate();
        for(Ball b:balls){if(b.held)continue;float ax=gx*dp(35),ay=gy*dp(35);switch(mode){case 1:ax+=random.nextFloat()*dp(2400)-dp(1200);ay+=random.nextFloat()*dp(2400)-dp(1200);break;case 2:ax=ay=0;break;case 3:if(magnet){ax+=(magnetX-b.x)*5;ay+=(magnetY-b.y)*5;}break;case 5:float dx=w/2f-b.x,dy=h/2f-b.y;ax=dx*1.2f-dy*2;ay=dy*1.2f+dx*2;break;case 6:ax+=(w/2f-b.x)*3;ay+=(h/2f-b.y)*3;break;case 7:ax=-ax;ay=-ay;break;
            case 10: {float dx10=w/2f-b.x,dy10=h/2f-b.y;ax=dx10*2.8f-dy10*1.1f;ay=dy10*2.8f+dx10*1.1f;break;}
            case 11: ax=0;ay=dp(480);if(b.y>h-radius-dp(4)&&Math.abs(b.vy)<dp(180)){b.vy=-dp(900+random.nextInt(300));b.vx=dp(random.nextInt(600)-300);}break;
            case 12: {float dx12=b.x-(magnet?magnetX:w/2f),dy12=b.y-(magnet?magnetY:h/2f);float d=Math.max(dp(20),(float)Math.hypot(dx12,dy12));ax=dx12/d*dp(700);ay=dy12/d*dp(700);break;}
            case 13: ax=dp(550)*(float)Math.sin(now/1e9);ay=gy*dp(12);break;
            case 14: ax=dp(35);ay=dp(500);if(b.y>=h-radius-dp(3)){b.y=radius;b.x=radius+random.nextFloat()*Math.max(1,w-2*radius);b.vy=dp(150);}break;
            case 15: ax=(w/2f-b.x)*2;ay=(h*.3f-b.y)*2+dp(240);break;
            case 16: ax=(w*.5f+(float)Math.sin(now/1e9)*w*.3f-b.x)*2;ay=(h*.5f+(float)Math.cos(now/1e9)*h*.3f-b.y)*2;break;}
            b.vx=Math.max(-dp(1800),Math.min(dp(1800),(b.vx+ax*strength*dt)*.995f));b.vy=Math.max(-dp(1800),Math.min(dp(1800),(b.vy+ay*strength*dt)*.995f));b.x+=b.vx*dt;b.y+=b.vy*dt;walls(b);}
        for(int i=0;i<balls.size();i++)for(int j=i+1;j<balls.size();j++){Ball a=balls.get(i),b=balls.get(j);if(a.held&&b.held)continue;float dx=b.x-a.x,dy=b.y-a.y,d=(float)Math.hypot(dx,dy);if(d>=2*radius)continue;if(d<.01f){dx=1;dy=0;d=1;}float nx=dx/d,ny=dy/d,over=2*radius-d,wa=a.held?0:b.held?1:.5f,wb=1-wa;a.x-=nx*over*wa;a.y-=ny*over*wa;b.x+=nx*over*wb;b.y+=ny*over*wb;float rel=(b.vx-a.vx)*nx+(b.vy-a.vy)*ny;if(rel<0){float impulse=-rel*1.6f;a.vx-=impulse*nx*wa;a.vy-=impulse*ny*wa;b.vx+=impulse*nx*wb;b.vy+=impulse*ny*wb;}}
        for(Ball b:balls){walls(b);int x=(int)(b.x-radius),y=(int)(b.y-radius);if(spin)b.view.setRotation(Math.max(-35,Math.min(35,b.vx/dp(15))));else b.view.setRotation(0);if(b.p.x!=x||b.p.y!=y){b.p.x=x;b.p.y=y;wm.updateViewLayout(b.view,b.p);}}
    }
    class EffectView extends View {
        final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        final float[] xs=new float[64], ys=new float[64], speeds=new float[64];
        EffectView(){super(MainActivity.this);for(int i=0;i<64;i++){xs[i]=random.nextFloat();ys[i]=random.nextFloat();speeds[i]=.04f+random.nextFloat()*.16f;}}
        protected void onDraw(Canvas c){super.onDraw(c);int width=getWidth(),height=getHeight();float t=(android.os.SystemClock.uptimeMillis()%120000)/1000f;
            if(mode==8){Random r=new Random(42);p.setColor(0xaaffffff);p.setStrokeWidth(dp(1));for(int i=0;i<14;i++){float x=width*.43f,y=height*.38f;for(int j=0;j<7;j++){float nx=x+(r.nextFloat()-.5f)*width*.36f,ny=y+(r.nextFloat()-.5f)*height*.33f;c.drawLine(x,y,nx,ny,p);x=nx;y=ny;}}}
            else if(mode==9){p.setColor(0x18ff2222);c.drawRect(0,0,width,height,p);for(int i=0;i<8;i++){float y=((ys[i]+t*speeds[i])%1)*height;p.setColor(i%2==0?0x55ff0033:0x4400ccff);c.drawRect(0,y,width,y+dp(4+i),p);}}
            else if(mode==19){float y=(t*.22f%1)*height;p.setColor(0x3300ffbb);c.drawRect(0,y-dp(36),width,y,p);p.setColor(0xaa00ffbb);c.drawRect(0,y,width,y+dp(2),p);}
            else if(mode==20){p.setColor(0x55ff1428);c.drawRect(0,0,width,height,p);}
            else {for(int i=0;i<64;i++){float x=xs[i]*width,y=((ys[i]+t*speeds[i]*(mode==21?-1:1))%1+1)%1*height;float r=dp(2+i%5);if(mode==17){p.setColor(0xbbffffff);c.drawCircle(x,y,r,p);}else if(mode==18){p.setColor(0xbbffdd77);c.drawLine(x-r,y,x+r,y,p);c.drawLine(x,y-r,x,y+r,p);}else if(mode==21){p.setColor(0x8877ddff);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(dp(1));c.drawCircle(x,y,r*3,p);p.setStyle(Paint.Style.FILL);}else if(mode==22){p.setColor(0xaa44ff88);p.setTextSize(dp(14));c.drawText(i%2==0?"1":"0",x,y,p);}}}
        }
    }
}
