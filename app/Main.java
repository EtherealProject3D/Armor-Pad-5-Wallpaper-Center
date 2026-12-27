package dev.pad.wallcenter;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.io.*;

public final class Main extends Activity {
    static final int BG=0xff0c161b, CARD=0xff17272e, TEXT=0xfff0f9fa, GRAY=0xffa7bdc5, MINT=0xff80e6c8;
    Button choose, apply;
    TextView status;
    RadioGroup destination;
    Preview preview;
    Bitmap image;
    byte[] encoded;
    NativeCrop service;
    boolean busy;
    int dp(float v){return Math.round(getResources().getDisplayMetrics().density*v);}
    GradientDrawable shape(int color,int radius){
        GradientDrawable d=new GradientDrawable();d.setCornerRadius(dp(radius));d.setColor(color);return d;
    }
    LinearLayout.LayoutParams box(int w,int h,int margin){
        LinearLayout.LayoutParams l=new LinearLayout.LayoutParams(w,h);l.topMargin=dp(margin);return l;
    }
    TextView label(String text,int size,int color,boolean bold){
        TextView t=new TextView(this);t.setText(text);t.setTextSize(size);t.setTextColor(color);
        t.setTypeface(Typeface.create(bold?"sans-serif-medium":"sans-serif",0));t.setGravity(Gravity.CENTER);
        return t;
    }
    Button button(String text,boolean main){
        Button b=new Button(this);b.setAllCaps(false);b.setText(text);b.setTextSize(16);
        b.setTextColor(main?BG:TEXT);b.setBackground(shape(main?MINT:0xff294048,16));
        b.setStateListAnimator(null);return b;
    }
    @Override public void onCreate(Bundle state){
        super.onCreate(state);
        ScrollView sc=new ScrollView(this);sc.setFillViewport(true);sc.setBackgroundColor(BG);
        sc.setOnApplyWindowInsetsListener((v,ins)->{
            Insets s=ins.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());
            v.setPadding(s.left+dp(18),s.top+dp(12),s.right+dp(18),s.bottom+dp(18));return ins;
        });
        LinearLayout col=new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL); col.setGravity(Gravity.CENTER);
        sc.addView(col,new FrameLayout.LayoutParams(-1,-2));
        TextView brand=label("ARMOR PAD  5  PRO",12,MINT,true);brand.setLetterSpacing(.16f);
        col.addView(brand,box(-1,-2,12));
        col.addView(label("Wallpaper Center",32,TEXT,true),box(-1,-2,5));
        preview=new Preview();preview.setBackground(shape(CARD,24));
        col.addView(preview,box(dp(632),dp(335),22));
        status=label("Checking the wallpaper service…",15,GRAY,false);
        col.addView(status,box(dp(600),-2,16));
        choose=button("Choose image",false);
        choose.setOnClickListener(v->{
            Intent pick=new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("image/*");
            try {startActivityForResult(pick,41);}catch(ActivityNotFoundException e){message("Android's file picker is unavailable.",true);}
        });
        col.addView(choose,box(dp(480),dp(55),18));
        destination=new RadioGroup(this);destination.setOrientation(LinearLayout.HORIZONTAL);destination.setGravity(Gravity.CENTER);
        String[] labels={"Home","Lock","Both"};
        for(int i=0;i<3;i++){
            RadioButton r=new RadioButton(this);r.setId(i+1);r.setText(labels[i]);r.setTextSize(16);r.setTextColor(TEXT);
            r.setButtonTintList(android.content.res.ColorStateList.valueOf(MINT));r.setPadding(dp(4),0,dp(14),0);
            destination.addView(r,new RadioGroup.LayoutParams(-2,dp(54)));
        }
        destination.check(3);col.addView(destination,box(-1,-2,10));
        apply=button("Apply wallpaper",true);col.addView(apply,box(dp(480),dp(58),8));
        apply.setOnClickListener(v->{
            int which=destination.getCheckedRadioButtonId();
            String name=which==1?"home screen":which==2?"lock screen":"home and lock screens";
            new AlertDialog.Builder(this).setTitle("Apply centered wallpaper?")
                .setMessage("Replace the wallpaper on your "+name+" with these two crops?")
                .setNegativeButton("Cancel",null).setPositiveButton("Apply",(d,w)->save(which)).show();
        });
        col.addView(label("Static wallpaper  ·  No background service",13,GRAY,false),box(-1,-2,17));
        setContentView(sc);controls(false);
        new Thread(()->{try{
            NativeCrop c=new NativeCrop();
            runOnUiThread(()->{service=c;message("Choose an image to preview both orientations.",false);controls(false);});
        }catch(Exception e){error(e);}}).start();
    }

    void message(String s,boolean fail){status.setTextColor(fail?0xffffac96:GRAY);status.setText(s);}
    void controls(boolean wait){
        busy=wait;choose.setEnabled(!wait && service!=null);choose.setAlpha(choose.isEnabled()?1f:.45f);
        apply.setEnabled(!wait && service!=null && encoded!=null);apply.setAlpha(apply.isEnabled()?1f:.35f);
        for(int i=0;i<3;i++)destination.getChildAt(i).setEnabled(!wait);
    }
    void error(Throwable e){
        android.util.Log.e("PadCenter","Operation failed",e);
        runOnUiThread(()->{controls(false);message(e instanceof IOException?e.getMessage():
            "Could not complete this operation ("+e.getClass().getSimpleName()+").",true);});
    }
    @Override protected void onActivityResult(int request,int result,Intent data){
        super.onActivityResult(request,result,data);
        if(request!=41 || result!=RESULT_OK || data==null || data.getData()==null || busy)return;
        Uri uri=data.getData();
        controls(true);message("Preparing centered crops…",false);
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
            image=square;encoded=bytes;preview.invalidate();choose.setText("Choose another image");
            message("Centered on the same point in both orientations.",false);controls(false);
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
        controls(true);message("Applying both crops…",false);
        new Thread(()->{try{
            service.apply(getApplicationContext(),encoded,which);
            runOnUiThread(()->{controls(false);message("Wallpaper applied. Rotate your tablet to check both views.",false);status.setTextColor(MINT);});
        }catch(Exception e){error(e);}}).start();
    }

    final class Preview extends View{
        final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
        Preview(){super(Main.this);setContentDescription("Portrait and landscape center crop previews");}
        @Override protected void onDraw(Canvas c){
            float u=Math.min((getWidth()-dp(62))/2.225f,getHeight()-dp(86));
            float left=(getWidth()-1.625f*u-dp(34))/2;
            drawFrame(c,left,dp(21),u*.625f,u,0);
            drawFrame(c,left+u*.625f+dp(34),dp(21)+u*.1875f,u,u*.625f,1);
        }
        void drawFrame(Canvas c,float l,float t,float w,float h,int i){
            RectF r=new RectF(l,t,l+w,t+h);
            Path clip=new Path();clip.addRoundRect(r,dp(10),dp(10),Path.Direction.CW);
            c.save();c.clipPath(clip);
            if(image!=null)c.drawBitmap(image,NativeCrop.crops.get(i),r,p);
            else {
                p.setShader(new LinearGradient(l,t,l+w,t+h,0xff2c515f,0xff396e6c,Shader.TileMode.CLAMP));
                c.drawRect(r,p);p.setShader(null);
                p.setColor(0xfff7d49a);c.drawCircle(r.centerX(),r.centerY(),dp(17),p);
                p.setColor(0xff244851);c.drawCircle(l+w*.84f,t+h*1.39f,h*.86f,p);
                p.setColor(0xff193b41);c.drawCircle(l+w*.1f,t+h*1.51f,h*.9f,p);
            }
            c.restore();p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(dp(1));p.setColor(0x55ffffff);c.drawPath(clip,p);
            p.setStyle(Paint.Style.FILL);p.setTextAlign(Paint.Align.CENTER);p.setTextSize(dp(15));p.setColor(TEXT);
            c.drawText(i==0?"Portrait":"Landscape",r.centerX(),getHeight()-dp(32),p);
            p.setTextSize(dp(12));p.setColor(GRAY);c.drawText(i==0?"1200 × 1920":"1920 × 1200",r.centerX(),getHeight()-dp(13),p);
        }
    }
}
