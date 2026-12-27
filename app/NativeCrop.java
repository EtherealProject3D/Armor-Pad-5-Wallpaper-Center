package dev.pad.wallcenter;

import android.app.WallpaperManager;
import android.content.Context;
import android.graphics.*;
import android.os.*;
import java.io.*;
import java.util.*;

// Local Android 15 IWallpaperManager wire layout verified on the Armor Pad 5 Pro.
// Calls are made as the app itself. Android enforces SET_WALLPAPER.
final class NativeCrop {
    static final String API = "android.app.IWallpaperManager";
    static final List<Point> screens = Arrays.asList(new Point(1200,1920),new Point(1920,1200));
    static final List<Rect> crops = Arrays.asList(new Rect(360,0,1560,1920),new Rect(0,360,1920,1560));
    static final int[] orientations = {0,1};
    private final IBinder binder;

    NativeCrop() throws Exception {
        if (Build.VERSION.SDK_INT!=35 || !Build.MODEL.equals("Armor Pad 5 Pro")
                || !Build.DISPLAY.equals("GQ8000BF3_NEEA_V13") || ProcessUser()!=0)
            throw new IOException("This build needs the tested Android 15 firmware and owner profile.");
        binder=(IBinder)Class.forName("android.os.ServiceManager")
            .getMethod("getService",String.class).invoke(null,"wallpaper");
        if(binder==null || !API.equals(binder.getInterfaceDescriptor()))
            throw new IOException("Wallpaper service is unavailable.");
        preview();
    }

    private static int ProcessUser() { return android.os.Process.myUid()/100000; }

    private void transact(int op, Parcel in, Parcel out) throws Exception {
        if (!binder.transact(op,in,out,0)) throw new IOException("Unsupported wallpaper service.");
        out.readException();
    }
    // Abort if the service doesn't predict exactly what is shown in the previews.
    private void preview() throws Exception {
        Parcel in=Parcel.obtain(), out=Parcel.obtain();
        try {
            in.writeInterfaceToken(API);
            in.writeTypedObject(new Point(1920,1920),0);
            in.writeTypedList(screens);
            in.writeIntArray(orientations);
            in.writeTypedList(crops);
            transact(7,in,out);
            if(!crops.equals(out.readArrayList(Rect.class.getClassLoader(), Rect.class)))
                throw new IOException("Android returned different crop bounds.");
        } finally {in.recycle();out.recycle();}
    }

    void apply(Context ctx, byte[] image, int destination) throws Exception {
        WallpaperManager manager=WallpaperManager.getInstance(ctx);
        if(!manager.isWallpaperSupported() || !manager.isSetWallpaperAllowed())
            throw new IOException("Wallpaper changes are disabled.");
        if (destination<1 || destination>3 || image.length==0) throw new IOException("Invalid selection.");
        preview();
        int which=destination==2?2:1;
        int old=manager.getWallpaperId(which);
        Parcel in=Parcel.obtain(), out=Parcel.obtain();
        try {
            in.writeInterfaceToken(API);
            in.writeString(null);
            in.writeString(ctx.getPackageName());
            in.writeIntArray(orientations);
            in.writeTypedList(crops);
            in.writeBoolean(true);
            in.writeInt(destination);
            in.writeStrongBinder(null);
            in.writeInt(0);
            transact(1,in,out);
            ParcelFileDescriptor fd=out.readTypedObject(ParcelFileDescriptor.CREATOR);
            if(fd==null) throw new IOException("Android declined the image.");
            try(OutputStream stream=new ParcelFileDescriptor.AutoCloseOutputStream(fd)){
                stream.write(image);
            }
        } finally {in.recycle();out.recycle();}
        for(int i=0;i<24;i++){
            Thread.sleep(250);
            int id=manager.getWallpaperId(which);
            if(id>0 && id!=old) return;
        }
        throw new IOException("Could not confirm the wallpaper change. Check your home screen.");
    }
}
