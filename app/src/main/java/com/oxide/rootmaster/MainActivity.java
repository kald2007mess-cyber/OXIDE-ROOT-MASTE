package com.oxide.rootmaster;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.content.Context;
import android.content.Intent;
import android.content.ClipboardManager;
import android.content.ClipData;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.LinkProperties;
import android.net.RouteInfo;
import android.provider.Settings;
import android.text.format.Formatter;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.widget.*;
import java.net.*;
import java.io.*;
import java.util.*;

public class MainActivity extends Activity {
    private final int BG=Color.rgb(8,8,13), PANEL=Color.rgb(19,13,29), PURPLE=Color.rgb(147,51,234),
            LILAC=Color.rgb(192,132,252), WHITE=Color.rgb(245,240,255), GREEN=Color.rgb(66,232,140), BLUE=Color.rgb(65,145,255);
    private final Handler handler=new Handler(Looper.getMainLooper());
    private LinearLayout root, cards, progressTrack, feedback;
    private TextView status, progressLabel, scanLabel;
    private ScanOrb scanOrb;
    private int progress=0;
    private boolean scanned=false, scanning=false, awaitingNetworkReturn=false;
    private String beforeLocalIp="Unavailable", beforePublicIp="Unavailable";
    private String report="";
    private final String[] stageNames={"DEVICE INFORMATION","ANDROID VERSION","NETWORK ANALYSIS","VPN / PROXY CHECK","ROOT INDICATORS","GOOGLE PLAY SERVICES","DATE & TIME SETTINGS","PUBLIC IP CHECK","FINALIZING REPORT"};
    private final String[] stageStates={"WAITING","WAITING","WAITING","WAITING","WAITING","WAITING","WAITING","WAITING","WAITING"};
    private final String[] cardNames={"DEVICE MODEL","ANDROID","LOCAL IP","PUBLIC IP","ROOT INDICATORS","NETWORK","VPN / PROXY","GOOGLE PLAY SERVICES","DATE & TIME","DNS SERVERS","GATEWAY","ANDROID ID"};
    private String[] cardValues={"Not scanned","Not scanned","Not scanned","Not scanned","Not scanned","Not scanned","Not scanned","Not scanned","Not scanned","Not scanned","Not scanned","Not scanned"};
    private int dp(float v){return (int)(v*getResources().getDisplayMetrics().density+.5f);}
    @Override public void onCreate(Bundle b){super.onCreate(b);getWindow().setStatusBarColor(BG);getWindow().setNavigationBarColor(BG);build();}
    private GradientDrawable shape(int color,int stroke,int radius){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));d.setStroke(dp(1),stroke);return d;}
    private TextView txt(String s,int size,int color){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);return t;}
    private void build(){
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setBackgroundColor(BG);
        root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setPadding(dp(20),dp(18),dp(20),dp(26));scroll.addView(root);
        LinearLayout header=new LinearLayout(this);header.setGravity(Gravity.CENTER_VERTICAL);header.setOrientation(LinearLayout.HORIZONTAL);
        TextView flame=txt("🔥",27,WHITE);flame.setGravity(Gravity.CENTER);flame.setBackground(shape(Color.rgb(35,17,51),PURPLE,14));header.addView(flame,new LinearLayout.LayoutParams(dp(48),dp(48)));
        LinearLayout brand=new LinearLayout(this);brand.setOrientation(1);brand.setPadding(dp(11),0,0,0);
        TextView oxide=txt("OXIDE",21,WHITE);oxide.setTypeface(null,1);brand.addView(oxide);
        brand.addView(txt("ROOT MASTER",11,LILAC));header.addView(brand,new LinearLayout.LayoutParams(0,-2,1));
        TextView online=txt("● ONLINE",10,GREEN);online.setPadding(dp(10),dp(7),dp(10),dp(7));online.setBackground(shape(Color.rgb(12,34,25),GREEN,20));header.addView(online);
        root.addView(header);addDivider(root);
        TextView title=txt("DEVICE SCANNER",23,WHITE);title.setTypeface(null,1);title.setGravity(Gravity.CENTER);LinearLayout.LayoutParams tp=new LinearLayout.LayoutParams(-1,-2);tp.topMargin=dp(24);root.addView(title,tp);
        TextView subtitle=txt("ADVANCED SYSTEM DIAGNOSTICS",10,LILAC);subtitle.setLetterSpacing(.13f);subtitle.setGravity(Gravity.CENTER);root.addView(subtitle);
        scanOrb=new ScanOrb(this);LinearLayout.LayoutParams op=new LinearLayout.LayoutParams(dp(220),dp(220));op.gravity=Gravity.CENTER;op.topMargin=dp(24);op.bottomMargin=dp(10);root.addView(scanOrb,op);
        scanOrb.setOnClickListener(v->{if(!scanning)showChangeConfirm();});
        scanLabel=txt("START IP CHANGE CHECK",11,GREEN);scanLabel.setTypeface(null,1);scanLabel.setGravity(Gravity.CENTER);root.addView(scanLabel);
        status=txt("●  SYSTEM READY",10,LILAC);status.setGravity(Gravity.CENTER);LinearLayout.LayoutParams sp=new LinearLayout.LayoutParams(-1,-2);sp.topMargin=dp(8);root.addView(status,sp);
        feedback=new LinearLayout(this);feedback.setOrientation(1);LinearLayout.LayoutParams fbp=new LinearLayout.LayoutParams(-1,-2);fbp.topMargin=dp(10);root.addView(feedback,fbp);
        LinearLayout progressHead=new LinearLayout(this);progressHead.setGravity(Gravity.CENTER_VERTICAL);progressHead.setPadding(0,dp(25),0,dp(9));
        TextView pl=txt("SCAN PROGRESS",10,WHITE);pl.setTypeface(null,1);progressHead.addView(pl,new LinearLayout.LayoutParams(0,-2,1));
        progressLabel=txt("0%",12,LILAC);progressLabel.setTypeface(null,1);progressHead.addView(progressLabel);root.addView(progressHead);
        progressTrack=new LinearLayout(this);progressTrack.setBackground(shape(Color.rgb(39,25,52),Color.rgb(39,25,52),20));progressTrack.setClipToOutline(true);root.addView(progressTrack,new LinearLayout.LayoutParams(-1,dp(8)));
        LinearLayout quick=new LinearLayout(this);quick.setOrientation(0);quick.setPadding(0,dp(16),0,dp(12));root.addView(quick);
        quick.addView(quickCard("▣","DEVICE","Android"),new LinearLayout.LayoutParams(0,-2,1));
        View gap=new View(this);quick.addView(gap,new LinearLayout.LayoutParams(dp(10),1));
        quick.addView(quickCard("⬡","SECURITY","ANALYSIS"),new LinearLayout.LayoutParams(0,-2,1));

        TextView stageTitle=txt("LIVE SCAN PROCESS",10,LILAC);stageTitle.setTypeface(null,1);LinearLayout.LayoutParams stp=new LinearLayout.LayoutParams(-1,-2);stp.topMargin=dp(15);stp.bottomMargin=dp(9);root.addView(stageTitle,stp);
        LinearLayout stages=new LinearLayout(this);stages.setOrientation(1);stages.setPadding(dp(12),dp(5),dp(12),dp(5));stages.setBackground(shape(PANEL,Color.rgb(66,37,91),15));root.addView(stages);
        for(int i=0;i<stageNames.length;i++){LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);row.setPadding(dp(3),dp(10),dp(3),dp(10));TextView name=txt(stageNames[i],9,WHITE);name.setTypeface(null,1);row.addView(name,new LinearLayout.LayoutParams(0,-2,1));TextView state=txt(stageStates[i],9,LILAC);state.setTag("stage"+i);row.addView(state);stages.addView(row);if(i<stageNames.length-1)addDivider(stages);}
        TextView resultTitle=txt("DEVICE DIAGNOSTIC REPORT",13,WHITE);resultTitle.setTypeface(null,1);LinearLayout.LayoutParams rp=new LinearLayout.LayoutParams(-1,-2);rp.topMargin=dp(23);rp.bottomMargin=dp(10);root.addView(resultTitle,rp);
        cards=new LinearLayout(this);cards.setOrientation(1);root.addView(cards);
        renderCards();cards.setVisibility(View.GONE);
        TextView foot=txt("OXIDE ROOT MASTER  •  DIAGNOSTICS ONLY",9,Color.rgb(116,99,137));foot.setGravity(Gravity.CENTER);LinearLayout.LayoutParams fp=new LinearLayout.LayoutParams(-1,-2);fp.topMargin=dp(20);root.addView(foot,fp);
        setContentView(scroll);
    }
    private View quickCard(String symbol,String label,String value){LinearLayout box=new LinearLayout(this);box.setOrientation(1);box.setPadding(dp(13),dp(12),dp(13),dp(12));box.setBackground(shape(PANEL,Color.rgb(74,39,102),13));TextView ic=txt(symbol,20,LILAC);box.addView(ic);TextView l=txt(label,9,Color.rgb(165,143,187));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(5);box.addView(l,lp);TextView v=txt(value,13,WHITE);v.setTypeface(null,1);box.addView(v);return box;}
    private void addDivider(LinearLayout parent){View line=new View(this);line.setBackgroundColor(Color.rgb(54,34,70));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,dp(1));p.topMargin=dp(12);p.bottomMargin=dp(12);parent.addView(line,p);}
    private void renderCards(){cards.removeAllViews();for(int i=0;i<cardNames.length;i+=2){LinearLayout row=new LinearLayout(this);row.setOrientation(0);for(int j=i;j<Math.min(i+2,cardNames.length);j++){final int k=j;LinearLayout box=new LinearLayout(this);box.setOrientation(1);box.setPadding(dp(12),dp(12),dp(8),dp(12));box.setBackground(shape(PANEL,Color.rgb(92,48,126),13));TextView label=txt(cardNames[j],9,LILAC);label.setTypeface(null,1);box.addView(label);TextView value=txt(cardValues[j],12,WHITE);value.setTypeface(null,1);value.setMaxLines(2);LinearLayout.LayoutParams vp=new LinearLayout.LayoutParams(-1,-2);vp.topMargin=dp(7);box.addView(value,vp);LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(0,dp(76),1);if(j%2==0)bp.rightMargin=dp(6);else bp.leftMargin=dp(6);row.addView(box,bp);}LinearLayout.LayoutParams rlp=new LinearLayout.LayoutParams(-1,-2);rlp.bottomMargin=dp(9);cards.addView(row,rlp);}}
    private boolean hasRootFiles(){String[] paths={"/system/bin/su","/system/xbin/su","/sbin/su","/system/app/Superuser.apk","/system/bin/.ext/.su"};for(String p:paths)if(new File(p).exists())return true;return false;}
    private String localIp(){try{LinkProperties lp=activeLinkProperties();if(lp!=null&&lp.getLinkAddresses()!=null){for(android.net.LinkAddress link:lp.getLinkAddresses()){InetAddress a=link.getAddress();if(a instanceof Inet4Address&&!a.isLoopbackAddress()&&!a.isLinkLocalAddress())return a.getHostAddress();}}}catch(Exception ignored){}return "Unavailable";}
    private NetworkCapabilities activeCaps(){try{ConnectivityManager cm=(ConnectivityManager)getSystemService(Context.CONNECTIVITY_SERVICE);Network n=cm==null?null:cm.getActiveNetwork();return cm==null||n==null?null:cm.getNetworkCapabilities(n);}catch(Exception e){return null;}}
    private String network(){NetworkCapabilities c=activeCaps();if(c==null||!c.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET))return "Offline / unavailable";if(c.hasTransport(NetworkCapabilities.TRANSPORT_WIFI))return "Wi-Fi";if(c.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR))return "Mobile data";if(c.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET))return "Ethernet";return "Connected (other)";}
    private String vpnProxy(){NetworkCapabilities c=activeCaps();boolean vpn=c!=null&&c.hasTransport(NetworkCapabilities.TRANSPORT_VPN);String host=System.getProperty("http.proxyHost");boolean proxy=host!=null&&!host.trim().isEmpty();return "VPN: "+(vpn?"Detected":"Not detected")+" | Proxy: "+(proxy?"Configured":"Not detected");}
    private String playServices(){try{getPackageManager().getPackageInfo("com.google.android.gms",0);return "Installed";}catch(Exception e){return "Not found / unavailable";}}
    private String dateTimeSetting(){try{return Settings.Global.getInt(getContentResolver(),Settings.Global.AUTO_TIME,0)==1?"Automatic time ON":"Automatic time OFF";}catch(Exception e){return "Unavailable";}}
    private String publicIp(){HttpURLConnection c=null;try{c=(HttpURLConnection)new URL("https://api.ipify.org").openConnection();c.setConnectTimeout(4500);c.setReadTimeout(4500);BufferedReader r=new BufferedReader(new InputStreamReader(c.getInputStream()));String s=r.readLine();r.close();return s==null?"Unavailable":s;}catch(Exception e){return "Unavailable";}finally{if(c!=null)c.disconnect();}}

    private String androidId(){try{String id=Settings.Secure.getString(getContentResolver(),Settings.Secure.ANDROID_ID);return id==null?"Unavailable":id;}catch(Exception e){return "Unavailable";}}
    private LinkProperties activeLinkProperties(){try{ConnectivityManager cm=(ConnectivityManager)getSystemService(Context.CONNECTIVITY_SERVICE);Network n=cm==null?null:cm.getActiveNetwork();return cm==null||n==null?null:cm.getLinkProperties(n);}catch(Exception e){return null;}}
    private String dnsServers(){LinkProperties lp=activeLinkProperties();if(lp==null||lp.getDnsServers()==null||lp.getDnsServers().isEmpty())return "Unavailable";StringBuilder out=new StringBuilder();for(InetAddress a:lp.getDnsServers()){if(out.length()>0)out.append(", ");out.append(a.getHostAddress());}return out.toString();}
    private String gateway(){LinkProperties lp=activeLinkProperties();if(lp==null||lp.getRoutes()==null)return "Unavailable";for(RouteInfo route:lp.getRoutes()){if(route.isDefaultRoute()&&route.getGateway()!=null)return route.getGateway().getHostAddress();}return "Unavailable";}
    private void openSystemSettings(String title,String action){new AlertDialog.Builder(this).setTitle(title).setMessage("Android will open its system settings. Make and save your change there. This app cannot guarantee that Android or your network provider supports every setting. Return and run a new scan to verify the actual values.").setNegativeButton("CANCEL",null).setPositiveButton("OPEN SETTINGS",(d,w)->{try{startActivity(new Intent(action));}catch(Exception e){showFailure("تعذر فتح "+title+". السبب: "+errorReason(e));}}).show();}
    private String errorReason(Exception e){String m=e.getMessage();return m==null||m.trim().isEmpty()?e.getClass().getSimpleName():m;}
    private void showFailure(String message){feedback.removeAllViews();feedback.setVisibility(View.VISIBLE);LinearLayout panel=new LinearLayout(this);panel.setOrientation(1);panel.setPadding(dp(13),dp(12),dp(13),dp(12));panel.setBackground(shape(Color.rgb(42,12,19),Color.rgb(239,68,68),12));TextView heading=txt("✕  فشلت العملية",14,Color.rgb(255,105,105));heading.setTypeface(null,1);panel.addView(heading);TextView detail=txt(message,12,WHITE);detail.setTextIsSelectable(true);LinearLayout.LayoutParams dp1=new LinearLayout.LayoutParams(-1,-2);dp1.topMargin=dp(7);panel.addView(detail,dp1);Button copy=new Button(this);copy.setText("نسخ سبب الفشل");copy.setTextColor(WHITE);copy.setAllCaps(false);copy.setBackground(shape(Color.rgb(91,20,32),Color.rgb(239,68,68),9));LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-1,dp(42));cp.topMargin=dp(8);panel.addView(copy,cp);copy.setOnClickListener(v->{try{ClipboardManager cm=(ClipboardManager)getSystemService(CLIPBOARD_SERVICE);cm.setPrimaryClip(ClipData.newPlainText("OXIDE error",message));Toast.makeText(this,"تم نسخ سبب الفشل",Toast.LENGTH_SHORT).show();}catch(Exception ex){Toast.makeText(this,"تعذر نسخ الرسالة",Toast.LENGTH_SHORT).show();}});feedback.addView(panel);}
    private void clearFailure(){if(feedback!=null)feedback.removeAllViews();}
    private void addManagementButton(LinearLayout parent,String label,String action){Button b=new Button(this);b.setText(label);b.setTextColor(WHITE);b.setAllCaps(false);b.setBackground(shape(Color.rgb(38,20,55),PURPLE,12));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,dp(48));p.bottomMargin=dp(8);parent.addView(b,p);b.setOnClickListener(v->openSystemSettings(label,action));}
    private void updateScanProgress(int value){progress=Math.max(0,Math.min(100,value));progressLabel.setText(progress+"%");progressTrack.removeAllViews();View fill=new View(MainActivity.this);fill.setBackground(shape(PURPLE,LILAC,20));int width=(int)(getResources().getDisplayMetrics().widthPixels*.88f*progress/100f);progressTrack.addView(fill,new LinearLayout.LayoutParams(Math.max(0,width),dp(8)));}
    private void markStage(int index,String state,int percent){handler.post(()->{setStage(index,state);updateScanProgress(percent);});}
    private void pauseScan(){try{Thread.sleep(700);}catch(InterruptedException e){Thread.currentThread().interrupt();}}
    private void startScan(){clearFailure();scanning=true;scanned=false;progress=0;updateScanProgress(0);scanOrb.setMode(1);scanLabel.setText("SCANNING DEVICE & NETWORK...");status.setText("OXIDE / SCANNING");status.setTextColor(LILAC);for(int i=0;i<stageStates.length;i++)setStage(i,"WAITING");cardValues=new String[]{"Waiting...","Waiting...","Waiting...","Waiting...","Waiting...","Waiting...","Waiting...","Waiting...","Waiting...","Waiting...","Waiting...","Waiting..."};cards.setVisibility(View.GONE);
        new Thread(()->{String[] vals=new String[12];try{
            markStage(0,"SCANNING",2);pauseScan();vals[0]=Build.MANUFACTURER+" "+Build.MODEL;vals[11]=androidId();markStage(0,"COMPLETED",11);
            markStage(1,"SCANNING",13);pauseScan();vals[1]="Android "+Build.VERSION.RELEASE+" (API "+Build.VERSION.SDK_INT+")";markStage(1,"COMPLETED",22);
            markStage(2,"SCANNING",24);pauseScan();vals[2]=localIp();vals[5]=network();vals[9]=dnsServers();vals[10]=gateway();markStage(2,"COMPLETED",33);
            markStage(3,"SCANNING",35);pauseScan();vals[6]=vpnProxy();markStage(3,"COMPLETED",44);
            markStage(4,"SCANNING",46);pauseScan();vals[4]=hasRootFiles()?"Possible root indicators detected":"No common root indicators detected";markStage(4,"COMPLETED",55);
            markStage(5,"SCANNING",57);pauseScan();vals[7]=playServices();markStage(5,"COMPLETED",66);
            markStage(6,"SCANNING",68);pauseScan();vals[8]=dateTimeSetting();markStage(6,"COMPLETED",77);
            markStage(7,"SCANNING",79);pauseScan();vals[3]=publicIp();markStage(7,"COMPLETED",88);
            markStage(8,"SCANNING",92);pauseScan();String[] names={"DEVICE MODEL","ANDROID","LOCAL IP","PUBLIC IP","ROOT INDICATORS","NETWORK","VPN / PROXY","GOOGLE PLAY SERVICES","DATE & TIME","DNS SERVERS","GATEWAY","ANDROID ID"};StringBuilder sb=new StringBuilder();for(int i=0;i<vals.length;i++)sb.append(names[i]).append(": ").append(vals[i]==null?"Unavailable":vals[i]).append("\n");sb.append("\nIMPORTANT: These are diagnostic indicators only. They do not prove why a game ban was issued.");String result=sb.toString();markStage(8,"COMPLETED",100);
            handler.post(()->{report=result;cardValues=vals;renderCards();cards.setVisibility(View.VISIBLE);scanning=false;scanned=true;scanOrb.setMode(2);scanLabel.setText("VIEW DIAGNOSTIC REPORT");status.setText("✓  SCAN COMPLETED");status.setTextColor(GREEN);});
        }catch(Exception e){handler.post(()->{scanning=false;status.setText("SCAN ERROR — TRY AGAIN");status.setTextColor(Color.RED);scanLabel.setText("RETRY SCAN");scanOrb.setMode(0);showFailure("فشل الفحص. السبب: "+errorReason(e));});}}).start();}

    private void setStage(int i,String value){for(int j=0;j<root.getChildCount();j++){View v=root.getChildAt(j);if(v instanceof LinearLayout)findStage((LinearLayout)v,i,value);}}
    private void findStage(LinearLayout l,int i,String value){for(int j=0;j<l.getChildCount();j++){View v=l.getChildAt(j);if(v instanceof TextView&&("stage"+i).equals(v.getTag())){String shown="COMPLETED".equals(value)?"✅  COMPLETED":("SCANNING".equals(value)?"♻️  SCANNING":"—  WAITING");((TextView)v).setText(shown);((TextView)v).setTextColor("COMPLETED".equals(value)?GREEN:("SCANNING".equals(value)?LILAC:Color.GRAY));}else if(v instanceof LinearLayout)findStage((LinearLayout)v,i,value);}}
    private void showPermissionInfo(){showChangeConfirm();}
    private void showChangeConfirm(){
        LinearLayout box=new LinearLayout(this);box.setOrientation(1);box.setPadding(dp(18),dp(12),dp(18),dp(8));
        TextView msg=txt("⚠️ سنحاول التحقق من عنوان جديد بعد إعادة اتصال Wi-Fi. افتح إعدادات Wi-Fi، افصل الشبكة ثم أعد الاتصال بها، وبعدها ارجع للتطبيق. إذا بقي Public IP كما هو، فالتغيير يتطلب إعادة اتصال WAN من الراوتر أو مساعدة مزود الإنترنت. التطبيق لا يستطيع فرض عنوان خارجي بنفسه.",13,WHITE);box.addView(msg);
        TextView timer=txt("انتظر 10 ثوانٍ لتفعيل الموافقة",12,LILAC);LinearLayout.LayoutParams tp=new LinearLayout.LayoutParams(-1,-2);tp.topMargin=dp(12);box.addView(timer,tp);
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle("تأكيد عملية الشبكة").setView(box).setNegativeButton("إلغاء",null).setPositiveButton("موافق (10)",null).create();
        dialog.setOnShowListener(v->{Button ok=dialog.getButton(AlertDialog.BUTTON_POSITIVE);ok.setEnabled(false);final int[] left={10};ok.setText("موافق ("+left[0]+")");Runnable tick=new Runnable(){public void run(){if(!dialog.isShowing())return;left[0]--;if(left[0]<=0){ok.setEnabled(true);ok.setText("موافق");}else{ok.setText("موافق ("+left[0]+")");handler.postDelayed(this,1000);}}};handler.postDelayed(tick,1000);ok.setOnClickListener(w->{if(!ok.isEnabled())return;dialog.dismiss();beginNetworkCheck();});});
        dialog.show();
    }
    private void beginNetworkCheck(){
        scanning=true;clearFailure();scanOrb.setMode(1);scanLabel.setText("CHECKING CURRENT IP...");status.setText("♻️  NETWORK CHECK");status.setTextColor(LILAC);updateScanProgress(5);
        new Thread(()->{beforeLocalIp=localIp();beforePublicIp=publicIp();handler.post(()->{updateScanProgress(20);awaitingNetworkReturn=true;scanning=false;try{startActivity(new Intent(Settings.ACTION_WIFI_SETTINGS));}catch(Exception e){awaitingNetworkReturn=false;showFailure("تعذر فتح إعدادات Wi-Fi: "+errorReason(e));}});}).start();
    }
    @Override protected void onResume(){super.onResume();if(awaitingNetworkReturn){awaitingNetworkReturn=false;verifyNetworkChange();}}
    private void verifyNetworkChange(){
        scanning=true;scanOrb.setMode(1);scanLabel.setText("VERIFYING IP CHANGE...");status.setText("♻️  VERIFYING NETWORK");
        new Thread(()->{String afterLocal="Unavailable",afterPublic="Unavailable";boolean localChanged=false,publicChanged=false;
            for(int attempt=0;attempt<4;attempt++){
                try{Thread.sleep(attempt==0?2500:4000);}catch(InterruptedException e){Thread.currentThread().interrupt();break;}
                afterLocal=localIp();afterPublic=publicIp();
                localChanged=!beforeLocalIp.equals("Unavailable")&&!afterLocal.equals("Unavailable")&&!beforeLocalIp.equals(afterLocal);
                publicChanged=!beforePublicIp.equals("Unavailable")&&!afterPublic.equals("Unavailable")&&!beforePublicIp.equals(afterPublic);
                final int pct=35+(attempt*20);handler.post(()->updateScanProgress(pct));
                if(localChanged||publicChanged)break;
            }
            final String localAfter=afterLocal,publicAfter=afterPublic;final boolean localDidChange=localChanged,publicDidChange=publicChanged;
            String details="LOCAL IP: "+beforeLocalIp+" → "+localAfter+"\nPUBLIC IP: "+beforePublicIp+" → "+publicAfter;
            handler.post(()->{scanning=false;updateScanProgress(100);scanOrb.setMode(2);scanLabel.setText("IP VERIFICATION RESULT");
                if(localDidChange||publicDidChange){status.setText("✓  IP CHANGE VERIFIED");status.setTextColor(GREEN);showSuccess("تم التحقق من تغيّر فعلي.\n"+(localDidChange?"LOCAL IP: CHANGED":"LOCAL IP: UNCHANGED")+"\n"+(publicDidChange?"PUBLIC IP: CHANGED":"PUBLIC IP: UNCHANGED")+"\n"+details);}
                else{status.setText("✕  IP NOT CHANGED");status.setTextColor(Color.RED);showFailure("لم يتم رصد أي استبدال بعد إعادة الاتصال ومحاولات التحقق.\n"+details+"\nLOCAL IP: اطلب من مسؤول الراوتر فحص DHCP أو حجز العنوان.\nPUBLIC IP: أعد اتصال WAN من لوحة الراوتر إن كانت متاحة، أو اطلب من مزود الإنترنت تغيير العنوان. قد يكون العنوان ثابتاً.");}
            });
        }).start();
    }
    private void showSuccess(String message){feedback.removeAllViews();LinearLayout panel=new LinearLayout(this);panel.setOrientation(1);panel.setPadding(dp(13),dp(12),dp(13),dp(12));panel.setBackground(shape(Color.rgb(10,38,28),GREEN,12));TextView title=txt("✓  تم رصد التغيير",14,GREEN);title.setTypeface(null,1);panel.addView(title);TextView body=txt(message,12,WHITE);body.setTextIsSelectable(true);panel.addView(body);Button copy=new Button(this);copy.setText("نسخ النتيجة");copy.setAllCaps(false);panel.addView(copy);copy.setOnClickListener(v->{((ClipboardManager)getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("IP result",message));Toast.makeText(this,"تم النسخ",Toast.LENGTH_SHORT).show();});feedback.addView(panel);}

    private void showConfirm(){new AlertDialog.Builder(this).setTitle("DEVICE DIAGNOSTIC REPORT").setMessage("Create a report using the latest device and network scan?").setNegativeButton("CANCEL",null).setPositiveButton("VIEW REPORT",(d,w)->showReport()).show();}
    private void showReport(){new AlertDialog.Builder(this).setTitle("DEVICE DIAGNOSTIC REPORT").setMessage(report+"\nDiagnostic report only. No device identifiers were changed and no ban bypass was performed.").setNegativeButton("CLOSE",null).setPositiveButton("SHARE REPORT",(d,w)->shareReport()).show();}
    private void shareReport(){Intent i=new Intent(Intent.ACTION_SEND);i.setType("text/plain");i.putExtra(Intent.EXTRA_SUBJECT,"OXIDE ROOT MASTER - Diagnostic Report");i.putExtra(Intent.EXTRA_TEXT,report+"\nDiagnostic report only; contact official game support for ban review.");startActivity(Intent.createChooser(i,"Share diagnostic report"));}
    private class ScanOrb extends View{
        private final Paint p=new Paint(3);private final Handler h=new Handler(Looper.getMainLooper());private float angle=0;private int mode=0;
        ScanOrb(Context c){super(c);setLayerType(View.LAYER_TYPE_SOFTWARE,null);h.post(new Runnable(){public void run(){angle=(angle+3)%360;invalidate();h.postDelayed(this,35);}});}
        void setMode(int m){mode=m;invalidate();}
        protected void onDraw(Canvas c){super.onDraw(c);float cx=getWidth()/2f,cy=getHeight()/2f,r=Math.min(cx,cy)-12;c.drawColor(Color.TRANSPARENT,PorterDuff.Mode.CLEAR);
            p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(dp(2));p.setColor(Color.rgb(72,36,101));c.drawCircle(cx,cy,r,p);
            p.setStrokeWidth(dp(3));p.setColor(mode==2?BLUE:GREEN);p.setShadowLayer(dp(13),0,0,mode==2?BLUE:GREEN);c.drawArc(cx-r+5,cy-r+5,cx+r-5,cy+r-5,angle,mode==1?275:315,false,p);p.clearShadowLayer();
            p.setStrokeWidth(dp(1));p.setColor(PURPLE);c.drawCircle(cx,cy,r-13,p);c.drawCircle(cx,cy,r-24,p);
            p.setStyle(Paint.Style.FILL);p.setColor(Color.rgb(18,11,28));c.drawCircle(cx,cy,r-27,p);
            p.setTextAlign(Paint.Align.CENTER);p.setTypeface(Typeface.create("sans-serif",Typeface.BOLD));p.setColor(mode==2?BLUE:GREEN);p.setTextSize(dp(24));c.drawText(mode==2?"REPORT":"CHECK",cx,cy+dp(3),p);
            p.setTextSize(dp(9));p.setColor(LILAC);p.setTypeface(Typeface.DEFAULT);c.drawText(mode==1?"VERIFYING":mode==2?"IP RESULT":"NETWORK IP",cx,cy+dp(25),p);
            p.setColor(mode==2?BLUE:GREEN);p.setStyle(Paint.Style.FILL);for(int i=0;i<8;i++){double a=Math.toRadians(angle+i*45);float x=cx+(float)Math.cos(a)*(r-5),y=cy+(float)Math.sin(a)*(r-5);c.drawCircle(x,y,dp(2),p);}
        }
    }
}