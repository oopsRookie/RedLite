package app.redlite;

import android.content.Context;
import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/** Disk media cache. Persistent user data must never be stored in this directory. */
public final class MediaCache {
    private MediaCache() {}
    public static File directory(Context c) { File f=new File(c.getCacheDir(),"media"); if(!f.exists()) f.mkdirs(); return f; }
    public static long bytes(Context c) { return size(directory(c)); }
    public static void trim(Context c) {
        int mb=c.getSharedPreferences(MainActivity.PREF,0).getInt(MainActivity.LIMIT,512);
        if(mb<=0)return;
        File dir=directory(c); long max=mb*1024L*1024L, total=size(dir); if(total<=max)return;
        List<File> files=new ArrayList<>(); collect(dir,files); Collections.sort(files,Comparator.comparingLong(File::lastModified));
        for(File f:files){if(total<=max)break;long n=f.length();if(f.delete())total-=n;}
    }
    public static void clear(Context c) { delete(directory(c)); directory(c).mkdirs(); }
    private static long size(File f){if(!f.exists())return 0;if(f.isFile())return f.length();long n=0;File[] a=f.listFiles();if(a!=null)for(File x:a)n+=size(x);return n;}
    private static void collect(File f,List<File> out){File[] a=f.listFiles();if(a!=null)for(File x:a){if(x.isDirectory())collect(x,out);else out.add(x);}}
    private static void delete(File f){if(!f.exists())return;if(f.isDirectory()){File[] a=f.listFiles();if(a!=null)for(File x:a)delete(x);}f.delete();}
}
