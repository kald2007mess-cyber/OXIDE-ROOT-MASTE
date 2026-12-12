package com.oxide.rootmaster;

import android.app.Activity;
import android.os.Bundle;
import android.os.Build;
import android.content.Context;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.wifi.WifiManager;
import android.text.format.Formatter;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import java.net.*;
import java.io.*;
import java.util.concurrent.*;

public class MainActivity extends Activity {
    private final int bg=Color.rgb(8,8,13), panel=Color.rgb(20,15,29), purple=Color.rgb(147,51,234), lilac=Color.rgb(192,132,252);
    private LinearLayout root, cards;
    private TextView status, scanButton;
    private boolean scanned=false;
    private String report="";
    private int dp(float v){return (int)(v*getResources().getDisplayMetrics().density+.5f);}
    @Override public void onCreate(Bundle b){super.onCreate(b); build();}
    private TextView text(String s,int size,int color){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);return t;}
    private void build(){
        ScrollView scroll=new ScrollView(this); scroll.setBackgroundColor(bg);
        root=new LinearLayout(this);root.setOrientation(1);root.setPadding(dp(20),dp(28),dp(20),dp(28));scroll.addView(root);
        TextView title=text("OXIDE",30,Color.WHITE);title.setTypeface(null,Typeface.BOLD);title.setGravity(Gravity.CENTER);root.addView(title);
        TextView sub=text("ROOT MASTER  •  DEVICE DIAGNOSTICS",11,lilac);sub.setGravity(Gravity.CENTER);root.addView(sub);
        scanButton=text("◉\nSCAN",22,Color.WHITE);scanButton.setGravity(Gravity.CENTER);scanButton.setTypeface(null,Typeface.BOLD);
        LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(dp(168),dp(168));bp.gravity=Gravity.CENTER;bp.topMargin=dp(30);bp.bottomMargin=dp(18);scanButton.setBackground(round(purple,dp(100)));root.addView(scanButton,bp);
        scanButton.setOnClickListener(v->{if(!scanned)runScan();else showBanReport();});
        status=text("READY TO SCAN",12,lilac);status.setGravity(Gravity.CENTER);root.addView(status);
        cards=new LinearLayout(this);cards.setOrientation(1);LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-1,-2);cp.topMargin=dp(22);root.addView(cards,cp);
        addCard("DEVICE MODEL",Build.MANUFACTURER+" "+Build.MODEL);
        addCard("ANDROID VERSION","Not scanned");
        addCard("PUBLIC IP","Not scanned");
        addCard("LOCAL IP","Not scanned");
        addCard("ROOT INDICATOR","Not scanned");
        addCard("NETWORK","Not scanned");
        TextView note=text("Diagnostics only. This app does not change IP addresses, device identifiers, game files, or server bans.",11,Color.LTGRAY);note.setGravity(Gravity.CENTER);note.setPadding(0,dp(22),0,0);root.addView(note);
        setContentView(scroll);
    }
    private android.graphics.drawable.GradientDrawable round(int c,int r){android.graphics.drawable.GradientDrawable d=new android.graphics.drawable.GradientDrawable();d.setColor(c);d.setCornerRadius(r);d.setStroke(dp(1),lilac);return d;}
    private void addCard(String label,String value){LinearLayout box=new LinearLayout(this);box.setOrientation(1);box.setPadding(dp(14),dp(11),dp(14),dp(11));box.setBackground(round(panel,dp(14)));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.bottomMargin=dp(10);cards.addView(box,p);TextView a=text(label,10,lilac);TextView b=text(value,15,Color.WHITE);b.setTypeface(null,Typeface.BOLD);box.addView(a);box.addView(b);}
    private boolean hasRootFiles(){String[] paths={"/system/bin/su","/system/xbin/su","/sbin/su","/system/app/Superuser.apk","/system/bin/.ext/.su"};for(String p:paths)if(new File(p).exists())return true;return false;}
    private String localIp(){try{WifiManager w=(WifiManager)getApplicationContext().getSystemService(WIFI_SERVICE);if(w!=null)return Formatter.formatIpAddress(w.getConnectionInfo().getIpAddress());}catch(Exception ignored){}return "Unavailable";}
    private String network(){ConnectivityManager cm=(ConnectivityManager)getSystemService(Context.CONNECTIVITY_SERVICE);if(cm==null)return "Unknown";Network n=cm.getActiveNetwork();NetworkCapabilities c=n==null?null:cm.getNetworkCapabilities(n);if(c==null)return "Offline";if(c.hasTransport(NetworkCapabilities.TRANSPORT_WIFI))return "Wi-Fi connected";if(c.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR))return "Mobile data connected";return "Connected";}
    private void runScan(){
        scanButton.setEnabled(false);status.setText("SCANNING • 0%");cards.removeAllViews();
        String model=Build.MANUFACTURER+" "+Build.MODEL, android="Android "+Build.VERSION.RELEASE+" (API "+Build.VERSION.SDK_INT+")", local=localIp(), net=network(), rootState=hasRootFiles()?"Possible root traces detected":"No common root traces found";
        new AsyncTask<Void,Integer,String>(){
            protected String doInBackground(Void...v){
                publishProgress(20);try{Thread.sleep(250);}catch(Exception ignored){}
                publishProgress(40);try{Thread.sleep(250);}catch(Exception ignored){}
                publishProgress(60);String pub="Unavailable";HttpURLConnection c=null;
                try{c=(HttpURLConnection)new URL("https://api.ipify.org").openConnection();c.setConnectTimeout(4000);c.setReadTimeout(4000);c.setRequestMethod("GET");BufferedReader r=new BufferedReader(new InputStreamReader(c.getInputStream()));pub=r.readLine();r.close();}catch(Exception ignored){}finally{if(c!=null)c.disconnect();}
                publishProgress(85);try{Thread.sleep(200);}catch(Exception ignored){}publishProgress(100);
                return "DEVICE MODEL: "+model+"\nANDROID: "+android+"\nPUBLIC IP: "+pub+"\nLOCAL IP: "+local+"\nROOT INDICATOR: "+rootState+"\nNETWORK: "+net;
            }
            protected void onProgressUpdate(Integer...p){status.setText("SCANNING • "+p[0]+"%");}
            protected void onPostExecute(String result){report=result;String[] lines=result.split("\n");for(String line:lines){int i=line.indexOf(':');if(i>0)addCard(line.substring(0,i),line.substring(i+1).trim());}status.setText("SCAN COMPLETE • 100%");scanButton.setText("◉\nBAN\nDIAGNOSTICS");scanButton.setBackground(round(Color.rgb(25,90,180),dp(100)));scanButton.setEnabled(true);scanned=true;}
        }.executeOnExecutor(AsyncTask.THREAD_POOL_EXECUTOR);
    }
    private void showBanReport(){new android.app.AlertDialog.Builder(this).setTitle("Review ban diagnostics").setMessage("Create a device and network diagnostic report to share with official game support?\n\nThis cannot remove a server-side ban.").setNegativeButton("CANCEL",null).setPositiveButton("CONTINUE",(d,w)->{IntentShare();}).show();}
    private void IntentShare(){android.content.Intent i=new android.content.Intent(android.content.Intent.ACTION_SEND);i.setType("text/plain");i.putExtra(android.content.Intent.EXTRA_SUBJECT,"OXIDE ROOT MASTER diagnostics");i.putExtra(android.content.Intent.EXTRA_TEXT,report+"\n\nDiagnostic report only; no ban bypass performed.");startActivity(android.content.Intent.createChooser(i,"Share diagnostic report"));}
}
