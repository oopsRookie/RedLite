package app.redlite;

import android.app.*;
import android.content.*;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.text.InputType;
import android.view.*;
import android.view.inputmethod.EditorInfo;
import android.widget.*;
import androidx.recyclerview.widget.RecyclerView;
import androidx.recyclerview.widget.StaggeredGridLayoutManager;

/** RedLite 0.2.0. Feed content is local demo content until a supported API is available. */
public final class MainActivity extends Activity {
    static final String PREF="redlite_settings", BG="background_enabled", BOOT="autostart_enabled", LIMIT="cache_limit_mb";
    private static final int RED=0xFFFF2442, INK=0xFF222226, MUTED=0xFF99999F;
    private LinearLayout root, body, nav;
    private int page=0;
    private final String[] tabs={"关注","发现","附近"};
    private int feedTab=1;

    @Override public void onCreate(Bundle b){super.onCreate(b); getWindow().setStatusBarColor(Color.WHITE);getWindow().setNavigationBarColor(Color.WHITE);getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);build();show(0);}
    private void build(){
        root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setBackgroundColor(Color.WHITE);setContentView(root);
        body=new LinearLayout(this);body.setOrientation(LinearLayout.VERTICAL);root.addView(body,new LinearLayout.LayoutParams(-1,0,1));
        nav=new LinearLayout(this);nav.setGravity(Gravity.CENTER);nav.setBackgroundColor(Color.WHITE);nav.setElevation(dp(8));root.addView(nav,new LinearLayout.LayoutParams(-1,dp(55)));
        String[] n={"首页","购物","＋","消息","我"};
        for(int i=0;i<n.length;i++){final int p=i;TextView t=label(n[i],i==2?25:12,i==2?Color.WHITE:MUTED,true);t.setGravity(Gravity.CENTER);if(i==2)t.setBackground(circle(RED));t.setOnClickListener(v->{if(p==2){toast("发布功能将在获得授权的数据接口后接入");}else show(p==0?0:p==3?3:p==4?4:1);});LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-1,1);lp.setMargins(dp(i==2?7:0),dp(i==2?8:0),dp(i==2?7:0),dp(i==2?8:0));nav.addView(t,lp);}
    }
    private void show(int p){page=p;body.removeAllViews();if(p==0)home();else if(p==1)discover();else if(p==3)messages();else profile();}
    private void home(){
        LinearLayout top=new LinearLayout(this);top.setGravity(Gravity.CENTER_VERTICAL);top.setPadding(dp(14),dp(7),dp(14),dp(4));
        TextView logo=label("小红书",19,INK,true);top.addView(logo,new LinearLayout.LayoutParams(dp(78),dp(42)));
        TextView search=label("⌕  搜索你感兴趣的内容",14,0xFF88888E,false);search.setGravity(Gravity.CENTER_VERTICAL);search.setPadding(dp(12),0,0,0);search.setBackground(round(0xFFF3F3F4,dp(9)));top.addView(search,new LinearLayout.LayoutParams(0,dp(36),1));search.setOnClickListener(v->show(1));
        TextView msg=label("♧",22,INK,false);msg.setGravity(Gravity.CENTER);top.addView(msg,new LinearLayout.LayoutParams(dp(42),dp(40)));msg.setOnClickListener(v->show(3));body.addView(top);
        LinearLayout channel=new LinearLayout(this);channel.setGravity(Gravity.CENTER_VERTICAL);channel.setPadding(dp(14),0,dp(14),0);String[] c={"关注","发现","附近"};
        for(int i=0;i<c.length;i++){final int ix=i;TextView t=label(c[i],i==feedTab?17:15,i==feedTab?INK:MUTED,i==feedTab);t.setGravity(Gravity.CENTER);t.setPadding(dp(12),dp(10),dp(12),dp(10));t.setOnClickListener(v->{feedTab=ix;show(0);});channel.addView(t);}
        TextView filter=label("☷",19,MUTED,false);filter.setGravity(Gravity.RIGHT|Gravity.CENTER_VERTICAL);channel.addView(filter,new LinearLayout.LayoutParams(0,dp(42),1));body.addView(channel);
        RecyclerView feed=new RecyclerView(this);feed.setClipToPadding(false);feed.setPadding(dp(7),dp(2),dp(7),dp(8));feed.setItemAnimator(null);feed.setLayoutManager(new StaggeredGridLayoutManager(2,StaggeredGridLayoutManager.VERTICAL));feed.setAdapter(new FeedAdapter());body.addView(feed,new LinearLayout.LayoutParams(-1,0,1));
    }
    private class FeedAdapter extends RecyclerView.Adapter<FeedHolder>{
        final String[][] posts={
            {"周末去了一趟海边，真的被治愈了","今天的海风和日落都刚刚好","旅行日记","♡ 2.3万","0","174"},
            {"把出租屋改造成温柔奶油风","低预算也能拥有舒服的小家","家居","♡ 8562","1","136"},
            {"一人食｜十分钟搞定工作日早餐","简单但幸福感满满的早餐搭配","美食","♡ 1.2万","2","142"},
            {"秋冬通勤穿搭分享","基础款也能穿出松弛感","穿搭","♡ 6341","3","180"},
            {"周末城市漫步路线","收藏这条不绕路的小众路线","城市探索","♡ 918","4","188"},
            {"桌面整理前后对比","清爽工作区真的能提升效率","日常","♡ 4210","5","150"},
            {"今天的天空是粉紫色的","下班路上随手拍","摄影","♡ 760","6","128"},
            {"新手也能学会的家常菜","厨房小白的成功记录","美食","♡ 3056","7","166"}
        };
        @Override public FeedHolder onCreateViewHolder(android.view.ViewGroup parent,int type){FrameLayout frame=new FrameLayout(MainActivity.this);frame.setLayoutParams(new RecyclerView.LayoutParams(-1,-2));return new FeedHolder(frame);}
        @Override public void onBindViewHolder(FeedHolder h,int pos){String[] p=posts[pos];h.frame.removeAllViews();h.frame.addView(makePost(p));}
        @Override public int getItemCount(){return posts.length;}
    }
    private static final class FeedHolder extends RecyclerView.ViewHolder{final FrameLayout frame;FeedHolder(FrameLayout f){super(f);frame=f;}}
    private View makePost(String[] p){
        int seed=Integer.parseInt(p[4]),height=Integer.parseInt(p[5]);int[][] colors={{0xFF78AFC1,0xFFEDB49A},{0xFFE8CDB8,0xFFB88D76},{0xFFF3C77E,0xFFDA8D58},{0xFFB7A5B7,0xFF756D80},{0xFFB8C9B7,0xFF6E8E83},{0xFFB8C7D2,0xFF71818F},{0xFFEDB4C5,0xFF9D8FB7},{0xFFE7B77C,0xFFB66E4C}};
        LinearLayout card=new LinearLayout(this);card.setOrientation(LinearLayout.VERTICAL);card.setBackground(round(Color.WHITE,dp(10)));card.setClipToOutline(true);
        String[] covers={"海边日落  ☀","奶油风小家","今日早餐","通勤穿搭","城市散步","桌面改造","晚霞时刻","家常料理"};TextView cover=label(covers[seed],16,Color.WHITE,true);cover.setGravity(Gravity.CENTER);cover.setBackground(gradient(colors[seed][0],colors[seed][1]));card.addView(cover,new LinearLayout.LayoutParams(-1,dp(height)));
        TextView h=label(p[0],14,INK,true);h.setPadding(dp(7),dp(8),dp(7),dp(3));card.addView(h);TextView d=label(p[1],12,0xFF66666C,false);d.setMaxLines(2);d.setPadding(dp(7),0,dp(7),dp(5));card.addView(d);
        LinearLayout foot=new LinearLayout(this);foot.setGravity(Gravity.CENTER_VERTICAL);foot.setPadding(dp(7),dp(4),dp(7),dp(9));TextView who=label("◉  RedLite用户",10,MUTED,false);foot.addView(who,new LinearLayout.LayoutParams(0,-2,1));foot.addView(label(p[3],10,MUTED,false));card.addView(foot);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.setMargins(dp(3),0,dp(3),dp(9));card.setLayoutParams(lp);card.setOnClickListener(v->detail(p[0],p[1],p[2],p[3],colors[seed]));return card;
    }
    private void detail(String title,String desc,String tag,String likes,int[] colors){body.removeAllViews();LinearLayout bar=new LinearLayout(this);bar.setPadding(dp(16),dp(10),dp(16),dp(10));TextView back=label("‹",28,INK,false);bar.addView(back);back.setOnClickListener(v->show(0));bar.addView(label("笔记详情",16,INK,true),new LinearLayout.LayoutParams(0,dp(40),1));body.addView(bar);TextView image=label("图片内容预览",18,Color.WHITE,true);image.setGravity(Gravity.CENTER);image.setBackground(gradient(colors[0],colors[1]));body.addView(image,new LinearLayout.LayoutParams(-1,dp(330)));TextView h=label(title,19,INK,true);h.setPadding(dp(16),dp(16),dp(16),dp(6));body.addView(h);TextView d=label(desc+"\n\n这里展示本地演示笔记。真实笔记数据将在获得合法授权的数据接口后接入。",14,INK,false);d.setPadding(dp(16),dp(4),dp(16),dp(16));body.addView(d);body.addView(label("#"+tag+"       "+likes,13,MUTED,false));}
    private void discover(){pageHeader("发现");EditText e=new EditText(this);e.setSingleLine(true);e.setTextSize(14);e.setHint("搜索笔记、用户、商品");e.setImeOptions(EditorInfo.IME_ACTION_SEARCH);e.setPadding(dp(14),0,dp(14),0);e.setBackground(round(0xFFF2F2F3,dp(10)));LinearLayout.LayoutParams ep=new LinearLayout.LayoutParams(-1,dp(42));ep.setMargins(dp(14),dp(4),dp(14),dp(14));body.addView(e,ep);body.addView(label("大家都在搜",16,INK,true));String[] keys={"周末旅行攻略","低成本改造出租屋","一人食晚餐","通勤穿搭","手机摄影技巧","好物分享"};for(String k:keys){TextView t=label("⌕    "+k,14,INK,false);t.setPadding(dp(16),dp(14),dp(16),dp(14));body.addView(t);}banner(body,"搜索接口待接入","当前为界面与交互演示，不会抓取或调用小红书非公开接口。",0xFFFFF4F4);}
    private void messages(){pageHeader("消息");banner(body,"暂时还没有消息","登录、通知和私信功能需要相应平台授权接口。",0xFFF7F7F8);}
    private void profile(){pageHeader("我");LinearLayout profile=new LinearLayout(this);profile.setGravity(Gravity.CENTER_VERTICAL);profile.setPadding(dp(18),dp(18),dp(18),dp(18));TextView av=label("R",24,Color.WHITE,true);av.setGravity(Gravity.CENTER);av.setBackground(circle(RED));profile.addView(av,new LinearLayout.LayoutParams(dp(58),dp(58)));LinearLayout names=new LinearLayout(this);names.setOrientation(LinearLayout.VERTICAL);names.setPadding(dp(12),0,0,0);names.addView(label("未登录",18,INK,true));names.addView(label("RedLite 本地体验账号",12,MUTED,false));profile.addView(names);body.addView(profile);LinearLayout stats=new LinearLayout(this);String[] s={"笔记\n—","收藏\n—","赞过\n—"};for(String x:s){TextView t=label(x,13,INK,true);t.setGravity(Gravity.CENTER);stats.addView(t,new LinearLayout.LayoutParams(0,dp(55),1));}body.addView(stats);section("创作与收藏");row("浏览历史","本地记录");row("我的收藏","本地收藏");row("离线缓存","缓存管理",()->settings());section("设置");row("设置与存储","后台、自启动、缓存上限",()->settings());row("关于 RedLite","版本 0.2.0");}
    private void settings(){body.removeAllViews();pageHeader("设置与存储");android.content.SharedPreferences pref=getSharedPreferences(PREF,0);
        section("后台运行");Switch bg=new Switch(this);bg.setText("允许后台常驻服务");bg.setTextSize(15);bg.setPadding(dp(16),dp(12),dp(16),dp(12));bg.setChecked(pref.getBoolean(BG,false));body.addView(bg);TextView help=label("开启后会显示持续通知，并为后续消息同步/通知功能保留后台运行能力。MIUI 可能仍需在系统设置中允许后台运行。",12,MUTED,false);help.setPadding(dp(16),0,dp(16),dp(12));body.addView(help);
        Switch boot=new Switch(this);boot.setText("开机后自动启动后台服务");boot.setTextSize(15);boot.setPadding(dp(16),dp(10),dp(16),dp(10));boot.setChecked(pref.getBoolean(BOOT,false));body.addView(boot);TextView bhelp=label("仅在允许后台服务时生效。MIUI 还可能需要手动允许自启动，系统省电策略可能限制启动。",12,MUTED,false);bhelp.setPadding(dp(16),0,dp(16),dp(12));body.addView(bhelp);
        bg.setOnCheckedChangeListener((v,on)->{pref.edit().putBoolean(BG,on).apply();if(on)startBg();else stopService(new Intent(this,BackgroundService.class));boot.setEnabled(on);if(!on){boot.setChecked(false);pref.edit().putBoolean(BOOT,false).apply();}});boot.setEnabled(pref.getBoolean(BG,false));boot.setOnCheckedChangeListener((v,on)->pref.edit().putBoolean(BOOT,on).apply());
        section("存储与缓存");long bytes=MediaCache.bytes(this);body.addView(label("当前媒体缓存占用："+human(bytes),14,INK,true));TextView tip=label("图片和媒体采用磁盘缓存，并按上限自动淘汰旧文件。账号资料、收藏和浏览记录与媒体缓存分开管理。",12,MUTED,false);tip.setPadding(dp(16),dp(6),dp(16),dp(10));body.addView(tip);
        int limit=pref.getInt(LIMIT,512);String[] options={"256 MB","512 MB（推荐）","1 GB","2 GB","不限额"};int[] values={256,512,1024,2048,0};int checked=1;for(int i=0;i<values.length;i++)if(values[i]==limit)checked=i;RadioGroup rg=new RadioGroup(this);rg.setPadding(dp(14),0,dp(14),0);for(int i=0;i<options.length;i++){RadioButton rb=new RadioButton(this);rb.setText(options[i]);rb.setId(100+i);rg.addView(rb);if(i==checked)rb.setChecked(true);}body.addView(rg);rg.setOnCheckedChangeListener((g,id)->{int ix=id-100;if(ix>=0&&ix<values.length)pref.edit().putInt(LIMIT,values[ix]).apply();});
        row("立即清理媒体缓存","清理后需要重新加载图片",()->new AlertDialog.Builder(this).setTitle("清理缓存？").setMessage("将删除 RedLite 的临时媒体缓存，不会清除账号资料或本地收藏。").setNegativeButton("取消",null).setPositiveButton("清理",(d,w)->{MediaCache.clear(this);toast("媒体缓存已清理");settings();}).show());row("系统应用设置","可在 MIUI 中单独管理自启动和省电策略",()->{try{startActivity(new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,android.net.Uri.parse("package:"+getPackageName())));}catch(Exception ignored){}});
        section("说明");banner(body,"当前版本 0.2.0","后台服务目前仅提供运行开关和生命周期框架，尚未执行真实同步任务。后续接入授权数据源后再启用实际任务。",0xFFF4F7FA);
    }
    private void pageHeader(String s){LinearLayout h=new LinearLayout(this);h.setPadding(dp(16),dp(12),dp(16),dp(10));h.addView(label(s,21,INK,true));body.addView(h);}
    private TextView section(String s){TextView t=label(s,14,MUTED,true);t.setPadding(dp(16),dp(17),dp(16),dp(7));body.addView(t);return t;}
    private void row(String title,String sub){row(title,sub,()->toast(title+"功能将在后续版本完善"));}
    private void row(String title,String sub,Runnable action){LinearLayout l=new LinearLayout(this);l.setGravity(Gravity.CENTER_VERTICAL);l.setPadding(dp(16),dp(12),dp(16),dp(12));LinearLayout v=new LinearLayout(this);v.setOrientation(LinearLayout.VERTICAL);v.addView(label(title,15,INK,false));v.addView(label(sub,11,MUTED,false));l.addView(v,new LinearLayout.LayoutParams(0,-2,1));l.addView(label("›",22,MUTED,false));body.addView(l);View line=new View(this);line.setBackgroundColor(0xFFF1F1F2);body.addView(line,new LinearLayout.LayoutParams(-1,dp(1)));l.setOnClickListener(vw->action.run());}
    private void banner(LinearLayout p,String title,String desc,int color){LinearLayout b=new LinearLayout(this);b.setOrientation(LinearLayout.VERTICAL);b.setPadding(dp(15),dp(13),dp(15),dp(13));b.setBackground(round(color,dp(12)));b.addView(label(title,14,INK,true));TextView d=label(desc,12,0xFF66666C,false);d.setPadding(0,dp(5),0,0);b.addView(d);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.setMargins(dp(14),dp(8),dp(14),dp(10));p.addView(b,lp);}
    private TextView label(String s,int size,int color,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);if(bold)t.setTypeface(null,Typeface.BOLD);return t;}
    private GradientDrawable round(int c,int r){GradientDrawable d=new GradientDrawable();d.setColor(c);d.setCornerRadius(r);return d;}private GradientDrawable circle(int c){GradientDrawable d=round(c,dp(50));return d;}private GradientDrawable gradient(int a,int b){return new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{a,b});}
    private int dp(float x){return (int)(x*getResources().getDisplayMetrics().density+.5f);}private void toast(String s){Toast.makeText(this,s,Toast.LENGTH_SHORT).show();}
    private void startBg(){if(Build.VERSION.SDK_INT>=26)startForegroundService(new Intent(this,BackgroundService.class));else startService(new Intent(this,BackgroundService.class));}
    private String human(long n){if(n<1024)return n+" B";if(n<1024*1024)return String.format(java.util.Locale.US,"%.1f KB",n/1024.0);return String.format(java.util.Locale.US,"%.1f MB",n/1048576.0);}
    
}
