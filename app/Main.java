package dev.pad.wallcenter;

import android.app.*;
import android.content.*;
import android.content.res.ColorStateList;
import android.graphics.*;
import android.graphics.drawable.*;
import android.net.Uri;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.io.*;

public final class Main extends Activity {
    static final int BG=0xff101114, TEXT=0xfff3f4f7, BLUE=0xff92bfff, GREY=0xffa5abb5;
    static final int[] ICONS={R.drawable.ic_home,R.drawable.ic_lock,R.drawable.ic_both};
    static final String[] LABELS={"Home screen","Lock screen","Both screens"};
    Button choose,apply;
    RadioGroup destination;
    Preview preview;
    Bitmap image;
    byte[] encoded;
    NativeCrop service;
    boolean busy=true;
    boolean sample=true;
    int dp(float n){return Math.round(getResources().getDisplayMetrics().density*n);}
    float sp(float n){return android.util.TypedValue.applyDimension(
        android.util.TypedValue.COMPLEX_UNIT_SP,n,getResources().getDisplayMetrics());}

    GradientDrawable shape(int color,float radius){
        GradientDrawable d=new GradientDrawable();
        d.setCornerRadius(dp(radius));d.setColor(color);return d;
    }
    RippleDrawable ripple(int color,float radius){
        return new RippleDrawable(ColorStateList.valueOf(0x2affffff),shape(color,radius),null);
    }
    Drawable glyph(int id,int shade){
        Drawable d=getDrawable(id).mutate();d.setTint(shade);return d;
    }
    TextView label(String str,float size,int color){
        TextView t=new TextView(this);
        t.setText(str);t.setTextSize(size);t.setTextColor(color);
        t.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
        t.setGravity(Gravity.CENTER_VERTICAL);return t;
    }
    ImageButton action(int icon,String name,View.OnClickListener listener){
        ImageButton b=new ImageButton(this);
        b.setImageDrawable(glyph(icon,TEXT));b.setContentDescription(name);
        b.setBackground(ripple(BG,26));b.setOnClickListener(listener);return b;
    }
    Button button(String title,boolean primary){
        Button b=new Button(this){
            @Override protected void onSizeChanged(int w,int h,int oldW,int oldH){
                super.onSizeChanged(w,h,oldW,oldH);
                if(!primary){
                    int pad=(int)((w-getPaint().measureText(getText().toString())-dp(38))/2);
                    setPadding(Math.max(0,pad),0,0,0);
                }
            }
        };
        b.setSingleLine(true);b.setAllCaps(false);b.setText(title);b.setTextSize(primary?18:17);
        b.setTextColor(primary?Color.WHITE:BLUE);b.setStateListAnimator(null);
        b.setBackground(ripple(primary?0xff397bea:0xff1c293e,primary?40:17));
        if(!primary){
            b.setCompoundDrawablesWithIntrinsicBounds(glyph(R.drawable.ic_photo,BLUE),null,null,null);
            b.setCompoundDrawablePadding(dp(14));b.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
        }
        return b;
    }

    @Override public void onCreate(Bundle state){
        super.onCreate(state);
        LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BG);
        root.setOnApplyWindowInsetsListener((v,ins)->{
            Insets s=ins.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());
            v.setPadding(s.left,s.top,s.right,s.bottom);
            return ins;
        });
        LinearLayout head=new LinearLayout(this);
        head.setGravity(Gravity.CENTER_VERTICAL);head.setPadding(dp(12),0,dp(14),0);
        head.addView(action(R.drawable.ic_back,"Back",v->finish()),dp(52),dp(52));
        TextView name=label(getTitle().toString(),23,TEXT);
        name.setPadding(dp(12),0,dp(6),0);
        name.setAutoSizeTextTypeUniformWithConfiguration(14,24,1,android.util.TypedValue.COMPLEX_UNIT_SP);
        name.setSingleLine(true);
        head.addView(name,new LinearLayout.LayoutParams(0,-1,1));
        head.addView(action(R.drawable.ic_info,"About",v->about()),dp(52),dp(52));
        root.addView(head,-1,dp(78));
        View line=new View(this);line.setBackgroundColor(0xff282a2e);root.addView(line,-1,dp(1));
        preview=new Preview();
        choose=button("Choose image",false);
        choose.setOnClickListener(v->{
            Intent pick=new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("image/*");
            try {startActivityForResult(pick,41);}
            catch(ActivityNotFoundException e){message("Android's file picker is unavailable.",true);}
        });

        destination=new RadioGroup(this);
        destination.setBackground(shape(0xff202226,19));
        destination.setOrientation(LinearLayout.VERTICAL);
        for(int i=0;i<3;i++){
            RadioButton r=new RadioButton(this);
            r.setId(i+1);r.setText(LABELS[i]);r.setTextSize(17);r.setButtonDrawable((Drawable)null);
            r.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);r.setPadding(dp(23),0,dp(23),0);
            r.setCompoundDrawablePadding(dp(17));r.setBackground(ripple(Color.TRANSPARENT,16));
            destination.addView(r,new RadioGroup.LayoutParams(-1,0,1));
        }
        destination.setOnCheckedChangeListener((group,id)->tintRows());
        destination.check(3);
        apply=button("Apply wallpaper",true);
        apply.setOnClickListener(v->{
            int which=destination.getCheckedRadioButtonId();
            String target=which==1?"home screen":which==2?"lock screen":"home and lock screens";
            String what=sample?"the included mountain scene":"your selected image";
            new AlertDialog.Builder(this).setTitle("Apply wallpaper?")
                .setMessage("Use "+what+" on your "+target+"?")
                .setNegativeButton("Cancel",null)
                .setPositiveButton("Apply",(d,w)->save(which)).show();
        });
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);
        scroll.addView(new Body(),new ScrollView.LayoutParams(-1,-2));
        root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        setContentView(root);
        controls(true);
        new Thread(()->{
            try{
                NativeCrop c=new NativeCrop();
                byte[] bytes;
                try(InputStream in=getResources().openRawResource(R.drawable.ridgeline)){
                    bytes=in.readAllBytes();
                }
                Bitmap landscape=BitmapFactory.decodeByteArray(bytes,0,bytes.length);
                runOnUiThread(()->{
                    service=c;encoded=bytes;image=landscape;preview.invalidate();controls(false);
                });
            }catch(Exception e){error(e);}
        }).start();
    }

    void tintRows(){
        for(int i=0;i<3;i++){
            RadioButton b=(RadioButton)destination.getChildAt(i);
            boolean active=b.isChecked();b.setTextColor(active?BLUE:TEXT);
            b.setCompoundDrawablesWithIntrinsicBounds(glyph(ICONS[i],active?BLUE:0xffc5c9d0),null,
                glyph(active?R.drawable.ic_on:R.drawable.ic_off,active?0xff70aaff:0xff959ba5),null);
        }
    }
    void about(){
        String version;
        try {
            version=getPackageManager().getPackageInfo(getPackageName(),0).versionName;
        } catch (android.content.pm.PackageManager.NameNotFoundException e) {
            version="unknown";
        }
        new AlertDialog.Builder(this).setTitle("Armor Pad 5 Wallpaper")
            .setMessage("Choose a still image or use the included mountain scene. Both previews share a center point. Wide and tall photos are cropped to a square first.\n\nAndroid keeps your wallpaper when you close this app. Choosing a wallpaper in another app can replace both crops.\n\nVersion "+version+"  ·  Armor Pad 5 Pro\nAndroid 15  ·  GQ8000BF3_NEEA_V13")
            .setPositiveButton("OK",null).show();
    }
    void message(String msg,boolean fail){
        if(isFinishing()||isDestroyed())return;
        if(fail)new AlertDialog.Builder(this).setTitle("Wallpaper unavailable")
            .setMessage(msg).setPositiveButton("OK",null).show();
        else Toast.makeText(this,msg,Toast.LENGTH_SHORT).show();
    }
    void controls(boolean wait){
        busy=wait;
        choose.setEnabled(!busy&&service!=null);
        apply.setEnabled(choose.isEnabled()&&encoded!=null);
        choose.setAlpha(choose.isEnabled()?1f:.48f);apply.setAlpha(apply.isEnabled()?1f:.42f);
        for(int i=0;i<3;i++)destination.getChildAt(i).setEnabled(!busy);
    }
    void error(Throwable e){
        runOnUiThread(()->{
            controls(false);
            message(e instanceof IOException && e.getMessage()!=null ? e.getMessage():
                "Could not complete this operation ("+e.getClass().getSimpleName()+").",true);
        });
    }
    @Override protected void onActivityResult(int request,int result,Intent data){
        super.onActivityResult(request,result,data);
        if(request!=41 || result!=RESULT_OK || data==null || data.getData()==null || busy)return;
        Uri uri=data.getData();controls(true);
        new Thread(()->{try{load(uri);}catch(Exception|OutOfMemoryError e){error(e);}}).start();
    }
    void load(Uri uri)throws Exception {
        // Limit memory use for large photos. ImageDecoder handles EXIF rotation.
        byte[] original=originalSquarePng(uri);
        ImageDecoder.Source src=original==null?ImageDecoder.createSource(getContentResolver(),uri):
                ImageDecoder.createSource(java.nio.ByteBuffer.wrap(original));
        Bitmap b=ImageDecoder.decodeBitmap(src,(decoder,info,source)->{
            int w=info.getSize().getWidth(),h=info.getSize().getHeight();
            if(info.isAnimated())throw new IllegalArgumentException("Select a still image.");
            float k=Math.min(1f,Math.min(1920f/Math.min(w,h),4096f/Math.max(w,h)));
            decoder.setTargetSize(Math.max(1,Math.round(w*k)),Math.max(1,Math.round(h*k)));
            decoder.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
        });
        int w=b.getWidth(),h=b.getHeight(),s=Math.min(w,h),x=(w-s)/2,y=(h-s)/2;
        Bitmap square=Bitmap.createBitmap(1920,1920,Bitmap.Config.ARGB_8888);
        Canvas canvas=new Canvas(square);canvas.drawColor(Color.BLACK);
        canvas.drawBitmap(b,new Rect(x,y,x+s,y+s),new Rect(0,0,1920,1920),new Paint(Paint.FILTER_BITMAP_FLAG));
        b.recycle();
        final byte[] bytes;
        if(original!=null)bytes=original;
        else {
            ByteArrayOutputStream dst=new ByteArrayOutputStream();
            if(!square.compress(Bitmap.CompressFormat.PNG,100,dst))throw new IOException("Cannot prepare this image.");
            bytes=dst.toByteArray();
        }
        runOnUiThread(()->{
            image=square;encoded=bytes;sample=false;preview.invalidate();
            preview.setContentDescription("Centered portrait and landscape previews of the selected image");controls(false);
        });
    }
    // Keep compatible PNGs byte-for-byte. Other files go through the normalized canvas.
    byte[] originalSquarePng(Uri uri)throws IOException{
        try(DataInputStream in=new DataInputStream(getContentResolver().openInputStream(uri))){
            byte[] header=new byte[24];in.readFully(header);
            java.nio.ByteBuffer h=java.nio.ByteBuffer.wrap(header);
            if(h.getLong()!=0x89504E470D0A1A0AL || h.getInt(16)!=1920 || h.getInt(20)!=1920)return null;
            ByteArrayOutputStream dest=new ByteArrayOutputStream();dest.write(header);
            byte[] buf=new byte[32768];
            for(int n;(n=in.read(buf))!=-1;){
                if(dest.size()+n>16*1024*1024)return null;
                dest.write(buf,0,n);
            }
            return dest.toByteArray();
        }
    }
    void save(int which){
        if(busy||encoded==null)return;
        controls(true);apply.setText("Applying…");
        new Thread(()->{try{
            service.apply(getApplicationContext(),encoded,which);
            runOnUiThread(()->{controls(false);message("Wallpaper applied",false);});
        }catch(Exception e){error(e);}
        finally{runOnUiThread(()->apply.setText("Apply wallpaper"));}}).start();
    }

    // Keep the same views, image and destination when the user rotates the tablet.
    final class Body extends ViewGroup {
        final TextView section=label("Apply to",16,GREY);
        final View[] rules=new View[2];
        Body(){
            super(Main.this);
            addView(preview);addView(choose);addView(section);addView(destination);addView(apply);
            for(int i=0;i<2;i++){
                rules[i]=new View(Main.this);rules[i].setBackgroundColor(0xff393b40);addView(rules[i]);
            }
        }
        final java.util.Map<View,Rect> bounds=new java.util.HashMap<>();
        void place(View child,int x,int y,int w,int h){
            bounds.put(child,new Rect(x,y,x+w,y+h));
            child.measure(MeasureSpec.makeMeasureSpec(Math.max(1,w),MeasureSpec.EXACTLY),
                          MeasureSpec.makeMeasureSpec(Math.max(1,h),MeasureSpec.EXACTLY));
        }
        @Override protected void onMeasure(int ws,int hs){
            int w=MeasureSpec.getSize(ws),h=MeasureSpec.getMode(hs)==MeasureSpec.UNSPECIFIED?0:MeasureSpec.getSize(hs);
            boolean wide=w>=dp(950);
            int pad=dp(wide?40:w<dp(550)?16:32),gap=dp(wide?32:24);
            int side=wide?Math.max(dp(340),Math.round(w*.309f)):w-2*pad;
            int panel=wide?w-2*pad-side-gap:side;
            int row=Math.max(dp(wide?76:72),Math.round(sp(29))+dp(20));
            int buttons=dp(62+64),labels=dp(64),space=dp(32);
            int controls=buttons+labels+row*3+space;
            int top=dp(wide?36:26);
            int minPanel=wide?controls:Math.min(dp(420),Math.round(panel*.76f));
            int height=Math.max(h,top*2+minPanel+(wide?0:controls+gap));
            int ph=height-2*top-(wide?0:controls+gap);
            int x=w-pad-side,y=wide?top:top+ph+gap;
            place(preview,pad,top,panel,ph);
            place(choose,x,y,side,dp(62));
            place(section,x+dp(5),y+dp(62),side-dp(5),labels);
            int listTop=y+dp(62)+labels;
            place(destination,x,listTop,side,3*row);
            for(int i=0;i<2;i++)place(rules[i],x+dp(64),listTop+(i+1)*row,side-dp(86),dp(1));
            place(apply,x,height-top-dp(64),side,dp(64));
            setMeasuredDimension(w,height);
        }
        @Override protected void onLayout(boolean changed,int l,int t,int r,int b){
            for(int i=0;i<getChildCount();i++){
                View v=getChildAt(i);Rect a=bounds.get(v);v.layout(a.left,a.top,a.right,a.bottom);
            }
        }
    }

    final class Preview extends View {
        final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
        Preview(){
            super(Main.this);
            setContentDescription("Portrait and landscape previews of the included mountain scene");
            GradientDrawable bg=new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{0xff24272e,0xff181b20});
            bg.setCornerRadius(dp(24));setBackground(bg);
        }
        @Override protected void onDraw(Canvas c){
            float space=Math.min(getWidth()*.077f,dp(52));
            float end=Math.min(dp(35),getWidth()*.052f);
            float u=Math.min((getWidth()-space-2*end)/1.625f,getHeight()-dp(103));
            float left=(getWidth()-1.625f*u-space)/2;
            drawFrame(c,left,u*.625f,u,0);
            drawFrame(c,left+u*.625f+space,u,u*.625f,1);
        }
        void drawFrame(Canvas c,float l,float w,float h,int i){
            float t=(getHeight()-dp(64)-h)/2;
            RectF frame=new RectF(l,t,l+w,t+h);
            float cx=frame.centerX();
            RectF bezel=new RectF(frame);bezel.inset(-dp(9),-dp(9));
            p.setStyle(Paint.Style.FILL);p.setColor(0xff07080a);
            c.drawRoundRect(bezel,dp(16),dp(16),p);
            p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(dp(1));p.setColor(0xff50535b);
            c.drawRoundRect(bezel,dp(16),dp(16),p);
            p.setStyle(Paint.Style.FILL);p.setColor(0xff343843);
            c.drawCircle(cx,t-dp(4.5f),dp(1.8f),p);
            if(image!=null){
                Path window=new Path();window.addRoundRect(frame,dp(8),dp(8),Path.Direction.CW);
                c.save();c.clipPath(window);p.setColor(Color.WHITE);
                c.drawBitmap(image,NativeCrop.crops.get(i),frame,p);c.restore();
            }
            p.setTextAlign(Paint.Align.CENTER);
            p.setTypeface(Typeface.create("sans-serif-medium",0));
            p.setTextSize(Math.min(sp(16),Math.min(dp(21),getWidth()*.044f)));
            p.setColor(0xffeff1f7);
            c.drawText(i==0?"Portrait":"Landscape",cx,getHeight()-dp(49),p);
            p.setTypeface(Typeface.DEFAULT);
            p.setTextSize(Math.min(sp(13),Math.min(dp(17),getWidth()*.034f)));
            p.setColor(0xffa4acb8);
            c.drawText(i==0?"1200 × 1920":"1920 × 1200",cx,getHeight()-dp(25),p);
        }
    }
}
