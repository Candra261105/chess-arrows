package org.chessarrows;

import android.app.*;
import android.content.*;
import android.content.pm.ServiceInfo;
import android.content.res.Configuration;
import android.graphics.*;
import android.hardware.display.*;
import android.media.*;
import android.media.projection.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.util.concurrent.*;
import static android.view.WindowManager.LayoutParams.*;

public class Overlay extends Service {
    private final Handler main = new Handler(Looper.getMainLooper());
    private final ExecutorService jobs = Executors.newSingleThreadExecutor();
    private WindowManager wm;
    private MediaProjection projection;
    private VirtualDisplay display;
    private ImageReader reader;
    private LinearLayout tools;
    private TextView status;
    private Layer layer;
    private Rect screen, board;
    private boolean busy, stopped;
    private PanelState panel;
    private LinearLayout extra;
    private Button scanButton, turnButton;
    private int generation;
    private boolean manualFrame;
    private final Runnable findNext=()->{
        if(!stopped && panel.attempts>0 && !busy){panel.attempts--;scan();}
    };
    private void cancelSearch(){
        panel.attempts=0;
        main.removeCallbacks(findNext);
    }
    private final int flags = FLAG_NOT_FOCUSABLE | FLAG_LAYOUT_IN_SCREEN | FLAG_LAYOUT_NO_LIMITS;
    private final WindowManager.LayoutParams surface = new WindowManager.LayoutParams(
        MATCH_PARENT,MATCH_PARENT,TYPE_APPLICATION_OVERLAY,flags|FLAG_NOT_TOUCHABLE,PixelFormat.TRANSLUCENT);
    private final WindowManager.LayoutParams bar = new WindowManager.LayoutParams(
        WRAP_CONTENT,WRAP_CONTENT,TYPE_APPLICATION_OVERLAY,FLAG_NOT_FOCUSABLE,PixelFormat.TRANSLUCENT);

    @Override public IBinder onBind(Intent i) { return null; }
    @Override public int onStartCommand(Intent i,int f,int id) {
        if(i==null || "stop".equals(i.getAction())) {stopSelf(); return START_NOT_STICKY;}
        if(projection!=null) return START_NOT_STICKY;
        NotificationManager nm=getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel("scan","Practice sessions",NotificationManager.IMPORTANCE_LOW));
        PendingIntent stop=PendingIntent.getService(this,0,new Intent(this,Overlay.class).setAction("stop"),PendingIntent.FLAG_IMMUTABLE);
        startForeground(7,new Notification.Builder(this,"scan").setSmallIcon(android.R.drawable.ic_menu_view)
            .setContentTitle("Chess Arrows · screen sharing").setContentText("Tap here to stop sharing")
            .setOngoing(true).setContentIntent(stop).build(),ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION);
        try {
            Intent grant=i.getParcelableExtra("grant");
            projection=getSystemService(MediaProjectionManager.class).getMediaProjection(Activity.RESULT_OK,grant);
            projection.registerCallback(new MediaProjection.Callback(){
                @Override public void onStop(){stopSelf();}
            },main);
            wm=getSystemService(WindowManager.class);
            screen=wm.getMaximumWindowMetrics().getBounds();
            display=projection.createVirtualDisplay("Practice board",screen.width(),screen.height(),
                getResources().getDisplayMetrics().densityDpi,DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,null,null,main);
            if(display==null) throw new IllegalStateException();
            panel=new PanelState(i.getBooleanExtra("bottom",false),
                i.getBooleanExtra("turn",false),i.getBooleanExtra("auto",false));
            initTools();
            if(panel.attempts>0){
                message("Auto · looking for board");
                main.postDelayed(findNext,1400);
            }
        } catch(RuntimeException e) {
            Toast.makeText(this,"Cannot start. Check screen and overlay permissions.",Toast.LENGTH_LONG).show();
            stopSelf();
        }
        return START_NOT_STICKY;
    }

    private void initTools() {
        layer=new Layer();
        surface.alpha=.75f;
        surface.layoutInDisplayCutoutMode=LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS;
        surface.gravity=bar.gravity=Gravity.TOP|Gravity.LEFT;
        bar.y=80;
        wm.addView(layer,surface);
        tools=new LinearLayout(this);
        tools.setOrientation(LinearLayout.VERTICAL);
        tools.setBackgroundColor(0xf512171b);
        status=new TextView(this);
        status.setTextColor(0xffadf27b);
        status.setPadding(dp(10),dp(4),dp(10),dp(4));
        status.setMinHeight(dp(44));
        status.setGravity(Gravity.CENTER_VERTICAL);
        status.setMaxWidth(Math.min(screen.width(),dp(265)));
        extra=new LinearLayout(this);
        extra.setVisibility(View.GONE);
        status.setOnClickListener(v->{
            if(!busy && !framing()){
                extra.setVisibility(extra.getVisibility()==View.VISIBLE?View.GONE:View.VISIBLE);
                status.setStateDescription(extra.getVisibility()==View.VISIBLE?"Expanded":"Collapsed");
            }
        });
        status.setOnTouchListener(new View.OnTouchListener(){
            int dx,dy;
            float x,y;
            boolean moved;
            public boolean onTouch(View v, MotionEvent e) {
                if(e.getAction()==MotionEvent.ACTION_DOWN) {
                    x=e.getRawX();y=e.getRawY();moved=false;
                    dx=bar.x-(int)e.getRawX(); dy=bar.y-(int)e.getRawY();
                } else if(e.getAction()==MotionEvent.ACTION_MOVE){
                    if(!moved && Math.hypot(e.getRawX()-x,e.getRawY()-y)<ViewConfiguration.get(v.getContext()).getScaledTouchSlop())return true;
                    moved=true;
                    bar.x=Math.max(0,Math.min(screen.width()-tools.getWidth(),(int)e.getRawX()+dx));
                    bar.y=Math.max(0,Math.min(screen.height()-tools.getHeight()-90,(int)e.getRawY()+dy));
                    wm.updateViewLayout(tools,bar);
                } else if(e.getAction()==MotionEvent.ACTION_UP && !moved)v.performClick();
                return true;
            }
        });
        tools.addView(status);
        LinearLayout row=new LinearLayout(this);
        tools.addView(row);
        scanButton=button(row,"Scan",v->{
            if(busy)return;
            cancelSearch();
            if(framing()){endFrame();clear();}else scan();
        });
        turnButton=button(row,panel.label(),v->{
            if(!panel.changeTurn(busy,framing()))return;
            cancelSearch();
            turnButton.setText(panel.label());
            scan();
        });
        button(row,"Stop",v->stopSelf());
        tools.addView(extra);
        button(extra,"Frame",v->{
            if(busy)return;
            cancelSearch();
            extra.setVisibility(View.GONE);
            manualFrame=false;
            board=null;
            layer.first=null;
            layer.moves=null;
            layer.invalidate();
            surface.flags=flags;
            wm.updateViewLayout(layer,surface);
            scanButton.setText("Cancel");
            turnButton.setEnabled(false);
            message("Tap top left");
        });
        button(extra,"Clear",v->{
            if(busy)return;
            cancelSearch();
            extra.setVisibility(View.GONE);
            clear();
        });
        wm.addView(tools,bar);
        message("Practice · tap Scan");
    }
    private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private boolean framing(){return (surface.flags&FLAG_NOT_TOUCHABLE)==0;}
    private void endFrame(){
        layer.first=null;
        surface.flags=flags|FLAG_NOT_TOUCHABLE;
        wm.updateViewLayout(layer,surface);
        scanButton.setText("Scan");
        turnButton.setEnabled(true);
    }
    private Button button(LinearLayout row,String text,View.OnClickListener listener) {
        Button b=new Button(this);
        b.setText(text);
        b.setAllCaps(false);
        b.setTextSize(13);
        b.setMinWidth(dp(54));
        b.setMinimumWidth(dp(54));
        b.setMinimumHeight(dp(48));
        b.setPadding(dp(7),0,dp(7),0);
        b.setOnClickListener(listener);
        row.addView(b);
        return b;
    }
    private void message(String text){
        status.setText("⠿  "+text+(framing()?"":"  ⋯"));
        status.setContentDescription(text+(framing()?"":". Tap for Frame and Clear. Drag to move."));
        status.setStateDescription(extra.getVisibility()==View.VISIBLE?"Expanded":"Collapsed");
    }
    private void clear(){
        layer.moves=null; layer.invalidate();
        message("Ready · tap Scan");
    }
    private void scan(){
        if(busy || stopped || (surface.flags&FLAG_NOT_TOUCHABLE)==0)return;
        busy=true;
        extra.setVisibility(View.GONE);
        clear();
        int token=++generation;
        tools.setVisibility(View.INVISIBLE);
        main.postDelayed(()->{
            if(stopped || generation!=token)return;
            try {
                reader=ImageReader.newInstance(screen.width(),screen.height(),PixelFormat.RGBA_8888,2);
                reader.setOnImageAvailableListener(r->capture(r,token),main);
                display.setSurface(reader.getSurface());
            } catch(RuntimeException e){finishScan(token,null,"Capture unavailable");}
        },220);
        main.postDelayed(()->finishScan(token,null,"Timed out · try again"),8000);
    }
    private void detach(){
        if(reader==null)return;
        try{display.setSurface(null);}catch(RuntimeException ignored){}
        // Closing the reader invalidates native buffers. Queue it after any in-flight scan.
        ImageReader old=reader;
        reader=null;
        jobs.execute(old::close);
    }
    private void capture(ImageReader r,int token){
        if(stopped || token!=generation || r!=reader)return;
        Image img;
        try{img=r.acquireLatestImage();}
        catch(RuntimeException e){finishScan(token,null,"Screen unavailable");return;}
        if(img==null)return;
        r.setOnImageAvailableListener(null,null);
        try{display.setSurface(null);}catch(RuntimeException ignored){}
        tools.setVisibility(View.VISIBLE);
        message("Looking for board…");
        boolean orientation=panel.flipped, side=panel.black;
        Rect fixed=manualFrame?board:null;
        jobs.execute(()->{
        Bitmap crop=null;
        try(img){
            Image.Plane plane=img.getPlanes()[0];
            int stride=plane.getRowStride();
            if(plane.getPixelStride()!=4)throw new IllegalStateException();
            java.nio.ByteBuffer source=plane.getBuffer();
            Rect box=fixed;
            if(box==null){
                int[] found=BoardFinder.locate(source,stride,img.getWidth(),img.getHeight());
                if(found==null){
                    main.post(()->{
                        if(stopped||token!=generation)return;
                        boolean retry=panel.attempts>0;
                        finishScan(token,null,retry?"Auto · looking for board":"No board · Scan or Frame");
                        if(retry)main.postDelayed(findNext,1700);
                    });
                    return;
                }
                box=new Rect(found[0],found[1],found[0]+found[2],found[1]+found[2]);
            }
            Rect detected=box;
            java.nio.ByteBuffer data=java.nio.ByteBuffer.allocate(box.width()*box.height()*4);
            for(int y=box.top;y<box.bottom;y++){
                int offset=y*stride+box.left*4;
                source.limit(offset+box.width()*4);
                source.position(offset);
                data.put(source);
            }
            data.flip();
            crop=Bitmap.createBitmap(box.width(),box.height(),Bitmap.Config.ARGB_8888);
            crop.copyPixelsFromBuffer(data);
            String[] moves=Scanner.scan(this,crop,orientation,side);
            main.post(()->{
                if(stopped||token!=generation)return;
                board=detected;
                finishScan(token,moves,String.join("  ",moves));
            });
        } catch(Exception | LinkageError e){
            String msg=e instanceof java.io.IOException?e.getMessage():"Analysis unavailable";
            main.post(()->finishScan(token,null,msg));
        } finally {if(crop!=null)crop.recycle();}
        });
    }
    private void finishScan(int token,String[] moves,String text){
        if(stopped || generation!=token)return;
        generation++;busy=false;detach();
        tools.setVisibility(View.VISIBLE);
        layer.moves=moves;
        layer.invalidate();
        message(text);
    }
    @Override public void onConfigurationChanged(Configuration c) {
        super.onConfigurationChanged(c);
        if(screen!=null && !screen.equals(wm.getMaximumWindowMetrics().getBounds()))stopSelf();
    }
    @Override public void onDestroy(){
        stopped=true;
        main.removeCallbacksAndMessages(null);
        detach();
        jobs.shutdown();
        if(display!=null)display.release();
        if(projection!=null)projection.stop();
        if(tools!=null && tools.isAttachedToWindow())wm.removeViewImmediate(tools);
        if(layer!=null && layer.isAttachedToWindow())wm.removeViewImmediate(layer);
        super.onDestroy();
    }
    class Layer extends View {
        Point first;
        String[] moves;
        Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
        Layer(){super(Overlay.this);}
        @Override public boolean onTouchEvent(MotionEvent e){
            if(e.getAction()!=MotionEvent.ACTION_UP)return true;
            int x=(int)e.getRawX(),y=(int)e.getRawY();
            if(first==null){
                first=new Point(x,y);message("Tap bottom right");invalidate();return true;
            }
            int w=x-first.x,h=y-first.y;
            if(w<160 || h<160 || Math.abs(w-h)>w*.08 || !screen.contains(first.x,first.y) || !screen.contains(x,y)){
                first=null;message("Try again · tap top left");invalidate();return true;
            }
            board=new Rect(first.x,first.y,x,y);
            manualFrame=true;
            endFrame();
            clear();
            return true;
        }
        private PointF point(String m,int i){
            int x=m.charAt(i)-'a',y='8'-m.charAt(i+1);
            return new PointF(board.left+board.width()*((panel.flipped?7-x:x)+.5f)/8,
                board.top+board.height()*((panel.flipped?7-y:y)+.5f)/8);
        }
        @Override protected void onDraw(Canvas c){
            int[] origin=new int[2];getLocationOnScreen(origin);
            c.translate(-origin[0],-origin[1]);
            if(first!=null){paint.setColor(Color.GREEN);c.drawCircle(first.x,first.y,14,paint);}
            if(moves==null||board==null)return;
            int[] palette={0xffadf27b,0xff6dd6ff,0xffffb673};
            float s=board.width()/8f;
            for(int i=moves.length-1;i>=0;i--){
                PointF a=point(moves[i],0),b=point(moves[i],2);
                float angle=(float)Math.toDegrees(Math.atan2(b.y-a.y,b.x-a.x));
                float d=(float)Math.hypot(b.x-a.x,b.y-a.y);
                c.save();c.translate(a.x,a.y);c.rotate(angle);
                paint.setColor(palette[i]);paint.setStrokeWidth(s*.14f);
                c.drawLine(0,0,d-s*.25f,0,paint);
                Path head=new Path();head.moveTo(d,0);head.lineTo(d-s*.36f,-s*.22f);head.lineTo(d-s*.36f,s*.22f);head.close();
                c.drawPath(head,paint);
                c.translate(.48f*d,0);c.rotate(-angle);
                c.drawCircle(0,0,.18f*s,paint);
                paint.setColor(Color.BLACK);paint.setTextSize(.26f*s);paint.setTextAlign(Paint.Align.CENTER);
                c.drawText(""+(i+1),0,.09f*s,paint);c.restore();
            }
        }
    }
}
