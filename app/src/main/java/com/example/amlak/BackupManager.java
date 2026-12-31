package com.example.amlak;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.util.Base64;
import android.widget.Toast;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.*;
import java.nio.charset.StandardCharsets;

public final class BackupManager {
    private static final int EXPORT=7101, IMPORT=7102;
    private BackupManager(){}
    public static void show(Activity a){new android.app.AlertDialog.Builder(a).setTitle("پشتیبان‌گیری و بازیابی").setItems(new String[]{"ساخت فایل پشتیبان","بازیابی از فایل پشتیبان"},(d,w)->{Intent i=new Intent(w==0?Intent.ACTION_CREATE_DOCUMENT:Intent.ACTION_OPEN_DOCUMENT);i.addCategory(Intent.CATEGORY_OPENABLE);i.setType("application/json");if(w==0)i.putExtra(Intent.EXTRA_TITLE,"amlak-backup.json");a.startActivityForResult(i,w==0?EXPORT:IMPORT);}).setNegativeButton("انصراف",null).show();}
    private static byte[] readAll(InputStream in)throws Exception{ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] b=new byte[8192];int n;while((n=in.read(b))>0){if(out.size()+n>12*1024*1024)throw new Exception("photo too large");out.write(b,0,n);}return out.toByteArray();}
    private static byte[] readPhoto(Activity a,String ref)throws Exception{if(ref.startsWith("content://")){try(InputStream in=a.getContentResolver().openInputStream(Uri.parse(ref))){return readAll(in);}}try(InputStream in=new FileInputStream(new File(ref))){return readAll(in);}}
    public static boolean handle(Activity a,int request,int result,Intent data){if((request!=EXPORT&&request!=IMPORT)||result!=Activity.RESULT_OK||data==null||data.getData()==null)return false;Uri uri=data.getData();try{
        if(request==EXPORT){JSONObject root=new JSONObject();root.put("app","AmlakMan");root.put("version",3);root.put("created",System.currentTimeMillis());JSONArray source=PropertyStorage.getProperties(a),packed=new JSONArray();
            for(int i=0;i<source.length();i++){JSONObject item=source.optJSONObject(i);if(item==null)continue;JSONObject copy=new JSONObject(item.toString());JSONArray refs=item.optJSONArray("photos");if(refs==null){refs=new JSONArray();if(!item.optString("photo").isEmpty())refs.put(item.optString("photo"));}JSONArray blobs=new JSONArray();for(int j=0;j<refs.length();j++){try{blobs.put(Base64.encodeToString(readPhoto(a,refs.optString(j)),Base64.NO_WRAP));}catch(Exception ex){blobs.put("");}}copy.put("photoBackup",blobs);packed.put(copy);}root.put("properties",packed);try(OutputStream out=a.getContentResolver().openOutputStream(uri)){if(out==null)throw new Exception("cannot open");out.write(root.toString().getBytes(StandardCharsets.UTF_8));}Toast.makeText(a,"فایل پشتیبان همراه تصاویر ذخیره شد.",Toast.LENGTH_LONG).show();return true;}
        StringBuilder text=new StringBuilder();try(InputStream in=a.getContentResolver().openInputStream(uri)){if(in==null)throw new Exception("cannot read");byte[] b=new byte[8192];int n;while((n=in.read(b))>0)text.append(new String(b,0,n,StandardCharsets.UTF_8));}JSONObject root=new JSONObject(text.toString());JSONArray arr=root.optJSONArray("properties");if(arr==null)throw new Exception("invalid backup");JSONArray restored=new JSONArray();
        for(int i=0;i<arr.length();i++){JSONObject item=arr.optJSONObject(i);if(item==null)continue;JSONArray blobs=item.optJSONArray("photoBackup"),refs=new JSONArray();if(blobs!=null)for(int j=0;j<blobs.length();j++){String encoded=blobs.optString(j);if(encoded.isEmpty())continue;byte[] bytes=Base64.decode(encoded,Base64.DEFAULT);File f=new File(a.getFilesDir(),"restored_"+System.currentTimeMillis()+"_"+i+"_"+j+".jpg");try(FileOutputStream out=new FileOutputStream(f)){out.write(bytes);}refs.put(f.getAbsolutePath());}item.remove("photoBackup");item.put("photos",refs);item.put("photo",refs.length()>0?refs.optString(0):"");restored.put(item);}
        new android.app.AlertDialog.Builder(a).setTitle("بازیابی اطلاعات").setMessage("فهرست فعلی املاک با اطلاعات فایل جایگزین می‌شود. تصاویر داخل فایل نیز بازیابی خواهند شد. ادامه می‌دهید؟").setNegativeButton("انصراف",null).setPositiveButton("بازیابی",(d,w)->{PropertyStorage.saveProperties(a,restored);Toast.makeText(a,"اطلاعات و تصاویر بازیابی شدند.",Toast.LENGTH_LONG).show();a.recreate();}).show();return true;
    }catch(Exception e){Toast.makeText(a,"فایل نامعتبر است یا عملیات انجام نشد.",Toast.LENGTH_LONG).show();return true;}}
}
