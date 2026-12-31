
package com.example.amlak;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.view.View;
import android.widget.*;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayList;

public class PropertyFormActivity extends Activity {

    EditText title,address,price,area,rooms,phone,notes;
    Spinner type, documentType, usageType, streetStatus, waterStatus, electricityStatus, gasStatus;
    TextView photoLabel;
    ArrayList<String> photos=new ArrayList<>();
    int index=-1;

    static final int PICK_IMAGES=44,TAKE_PHOTO=45;

    @Override
    public void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        index=getIntent().getIntExtra("index",-1);

        LinearLayout root=new LinearLayout(this);
        root.setOrientation(1);
        root.setPadding(18,18,18,18);
        root.setBackgroundColor(0xFF0D0D0D);

        ScrollView sc=new ScrollView(this);
        sc.addView(root);

        TextView heading=new TextView(this);
        heading.setText(index<0?"ثبت آگهی جدید":"ویرایش آگهی");
        heading.setTextSize(23);
        heading.setTextColor(0xFFF0D18D);
        heading.setTypeface(null, android.graphics.Typeface.BOLD);
        heading.setGravity(android.view.Gravity.CENTER);
        heading.setPadding(0,dp(10),0,dp(18));
        root.addView(heading);

        title=field(root,"عنوان ملک *");
        address=field(root,"آدرس و محله *");
        price=field(root,"قیمت به تومان *");
        area=field(root,"متراژ (متر)");
        rooms=field(root,"تعداد اتاق");
        phone=field(root,"شماره تماس مالک");

        type=new Spinner(this);
        type.setAdapter(spinnerAdapter(new String[]{
            "اجاره مسکونی", "فروش مسکونی", "فروش تجاری",
            "اجاره تجاری", "زمین و کلنگی", "مشارکت"
        }));
        styleSpinner(type);

        String initialType=getIntent().getStringExtra("type");

        if(initialType!=null) {
            for(int i=0;i<type.getCount();i++) {
                if(type.getItemAtPosition(i).toString().equals(initialType)) {
                    type.setSelection(i);
                    break;
                }
            }
        }

        root.addView(type);

        documentType=choice(root,"نوع سند",new String[]{"-", "تک‌برگ", "شش‌دانگ", "منگوله‌دار", "قولنامه‌ای", "مشاع", "اوقافی", "سایر"});
        usageType=choice(root,"کاربری",new String[]{"-", "مسکونی", "تجاری", "اداری", "کشاورزی", "باغی", "صنعتی", "مختلط"});
        streetStatus=choice(root,"وضعیت خیابان",new String[]{"-", "آسفالت", "بتنی", "خاکی", "سنگ‌فرش", "بن‌بست", "اصلی"});
        waterStatus=choice(root,"وضعیت آب",new String[]{"-", "دارد", "ندارد", "اشتراکی"});
        electricityStatus=choice(root,"وضعیت برق",new String[]{"-", "دارد", "ندارد", "اشتراکی"});
        gasStatus=choice(root,"وضعیت گاز",new String[]{"-", "دارد", "ندارد", "اشتراکی"});

        notes=field(root,"توضیحات و امکانات ملک");

        Button camera=button("📷 عکس‌برداری با دوربین");
        root.addView(camera);

        camera.setOnClickListener(v->{
            Intent in=new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
            if(in.resolveActivity(getPackageManager())!=null)
                startActivityForResult(in,TAKE_PHOTO);
            else
                Toast.makeText(this,"دوربین در دسترس نیست",Toast.LENGTH_SHORT).show();
        });

        Button gallery=button("▧ انتخاب چند عکس از گالری");
        root.addView(gallery);

        gallery.setOnClickListener(v->{
            Intent in=new Intent(Intent.ACTION_OPEN_DOCUMENT);
            in.addCategory(Intent.CATEGORY_OPENABLE);
            in.setType("image/*");
            in.putExtra(Intent.EXTRA_ALLOW_MULTIPLE,true);
            startActivityForResult(in,PICK_IMAGES);
        });

        photoLabel=new TextView(this);
        photoLabel.setText("هنوز عکسی انتخاب نشده است");
        photoLabel.setTextColor(0xFFFFFFFF);
        photoLabel.setPadding(0,10,0,12);
        root.addView(photoLabel);

        Button save=button(index<0?"ذخیره آگهی":"ذخیره تغییرات");
        root.addView(save);
        save.setOnClickListener(v->save());

        if(index>=0) load();

        setContentView(sc);
    }

    EditText field(LinearLayout p,String h) {
        EditText e=new EditText(this);
        e.setHint(h);

        // رنگ نوشته سفید
        e.setTextColor(0xFFFFFFFF);

        // رنگ متن راهنما خاکستری روشن
        e.setHintTextColor(0xFFBDBDBD);

        e.setTextSize(15);
        e.setPadding(16,14,16,14);
        e.setMinHeight(dp(56));
        e.setBackground(roundField());
        e.setElevation(dp(1));

        if(h.contains("توضیحات")) {
            e.setMinHeight(dp(150));
            e.setSingleLine(false);
            e.setGravity(android.view.Gravity.TOP|android.view.Gravity.RIGHT);
            e.setInputType(android.text.InputType.TYPE_CLASS_TEXT|
                android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE|
                android.text.InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        }

        p.addView(e,new LinearLayout.LayoutParams(-1,-2));
        return e;
    }

    Spinner choice(LinearLayout parent,String hint,String[] values) {
        TextView label=new TextView(this);
        label.setText(hint);
        label.setTextColor(0xFFE2BD78);
        label.setTextSize(14);
        label.setPadding(4,12,4,4);
        parent.addView(label);

        Spinner spinner=new Spinner(this);
        spinner.setAdapter(spinnerAdapter(values));
        styleSpinner(spinner);

        LinearLayout.LayoutParams params =
            new LinearLayout.LayoutParams(-1,dp(58));
        params.setMargins(0,0,0,dp(5));
        parent.addView(spinner,params);
        return spinner;
    }

    ArrayAdapter<String> spinnerAdapter(String[] values) {
        return new ArrayAdapter<String>(this,
            android.R.layout.simple_spinner_dropdown_item, values) {

            @Override
            public View getView(int position, View convertView,
                                android.view.ViewGroup parent) {
                TextView view=(TextView)super.getView(position,convertView,parent);
                view.setTextColor(0xFFF4E8CF);
                view.setTextSize(15);
                view.setGravity(android.view.Gravity.CENTER_VERTICAL |
                    android.view.Gravity.RIGHT);
                view.setPadding(dp(14),dp(8),dp(14),dp(8));
                return view;
            }

            @Override
            public View getDropDownView(int position, View convertView,
                                        android.view.ViewGroup parent) {
                TextView view=(TextView)super.getDropDownView(position,convertView,parent);
                view.setTextColor(0xFF29231A);
                view.setTextSize(15);
                view.setGravity(android.view.Gravity.CENTER_VERTICAL |
                    android.view.Gravity.RIGHT);
                view.setPadding(dp(16),dp(13),dp(16),dp(13));
                view.setBackgroundColor(position%2==0 ?
                    0xFFFFFBF3 : 0xFFF2EBDD);
                return view;
            }
        };
    }

    void styleSpinner(Spinner spinner) {
        android.graphics.drawable.GradientDrawable bg =
            new android.graphics.drawable.GradientDrawable();
        bg.setColor(0xFF24282D);
        bg.setCornerRadius(dp(13));
        bg.setStroke(dp(2),0xFFD6AD61);
        spinner.setBackground(bg);
        spinner.setPopupBackgroundDrawable(
            new android.graphics.drawable.ColorDrawable(0xFFFFFBF3));
        spinner.setPadding(dp(8),dp(4),dp(8),dp(4));
        spinner.setElevation(dp(2));
    }

    int dp(int v) {
        return (int)(v*getResources().getDisplayMetrics().density+.5f);
    }

    android.graphics.drawable.GradientDrawable roundField() {
        android.graphics.drawable.GradientDrawable d =
            new android.graphics.drawable.GradientDrawable();
        d.setColor(0xFF171717);
        d.setCornerRadius(dp(12));
        d.setStroke(dp(1),0xFFC7A35B);
        return d;
    }

    Button button(String s) {
        Button b=new Button(this);
        b.setText(s);
        b.setAllCaps(false);
        b.setTextColor(0xFF080808);
        b.setBackgroundTintList(
            android.content.res.ColorStateList.valueOf(0xFFC7A35B));
        b.setPadding(8,10,8,10);
        return b;
    }

    void setChoice(Spinner spinner,String value) {
        for(int i=0;i<spinner.getCount();i++)
            if(spinner.getItemAtPosition(i).toString().equals(value)) {
                spinner.setSelection(i);
                return;
            }
    }

    void load() {
        JSONObject o=PropertyStorage.getProperties(this).optJSONObject(index);

        if(o==null) {
            finish();
            return;
        }

        title.setText(o.optString("title"));
        address.setText(o.optString("address"));
        price.setText(o.optString("price"));
        area.setText(o.optString("area"));
        rooms.setText(o.optString("rooms"));
        phone.setText(o.optString("phone"));
        notes.setText(o.optString("notes"));

        setChoice(documentType,o.optString("documentType","-"));
        setChoice(usageType,o.optString("usageType","-"));
        setChoice(streetStatus,o.optString("streetStatus","-"));
        setChoice(waterStatus,o.optString("waterStatus","-"));
        setChoice(electricityStatus,o.optString("electricityStatus","-"));
        setChoice(gasStatus,o.optString("gasStatus","-"));

        String t=o.optString("type");

        for(int i=0;i<type.getCount();i++) {
            if(type.getItemAtPosition(i).toString().equals(t)) {
                type.setSelection(i);
                break;
            }
        }

        JSONArray a=o.optJSONArray("photos");

        if(a!=null) {
            for(int i=0;i<a.length();i++) {
                photos.add(a.optString(i));
            }
        }

        if(photos.isEmpty()&&!o.optString("photo").isEmpty()) {
            photos.add(o.optString("photo"));
        }

        updatePhotoLabel();
    }

    @Override
    protected void onActivityResult(int req,int res,Intent data) {
        super.onActivityResult(req,res,data);

        if(res!=RESULT_OK||data==null)return;

        if(req==PICK_IMAGES) {
            try {
                if(data.getClipData()!=null) {
                    for(int i=0;i<data.getClipData().getItemCount();i++) {
                        Uri u=data.getClipData().getItemAt(i).getUri();
                        persist(u);
                        photos.add(u.toString());
                    }
                } else if(data.getData()!=null) {
                    Uri u=data.getData();
                    persist(u);
                    photos.add(u.toString());
                }
            } catch(Exception ignored) {}

            updatePhotoLabel();

        } else if(req==TAKE_PHOTO) {
            Object obj=data.getExtras()==null?null:data.getExtras().get("data");

            if(obj instanceof Bitmap) {
                try {
                    File f=new File(
                        getFilesDir(),
                        "property_"+System.currentTimeMillis()+".jpg"
                    );

                    FileOutputStream out=new FileOutputStream(f);
                    ((Bitmap)obj).compress(Bitmap.CompressFormat.JPEG,92,out);
                    out.close();

                    photos.add(f.getAbsolutePath());
                    updatePhotoLabel();

                } catch(Exception e) {
                    Toast.makeText(this,"ذخیره عکس دوربین ناموفق بود",
                        Toast.LENGTH_SHORT).show();
                }
            }
        }
    }

    void persist(Uri u) {
        try {
            getContentResolver().takePersistableUriPermission(
                u,Intent.FLAG_GRANT_READ_URI_PERMISSION
            );
        } catch(Exception ignored) {}
    }

    void updatePhotoLabel() {
        photoLabel.setText(photos.size()+" عکس انتخاب شده است");
    }

    void save() {
        String t=title.getText().toString().trim();
        String a=address.getText().toString().trim();
        String p=price.getText().toString().trim();

        if(t.isEmpty()||a.isEmpty()||p.isEmpty()) {
            Toast.makeText(this,"عنوان، آدرس و قیمت الزامی است",
                Toast.LENGTH_SHORT).show();
            return;
        }

        JSONObject o=new JSONObject();

        try {
            o.put("title",t);
            o.put("address",a);
            o.put("price",p);
            o.put("area",area.getText().toString().trim());
            o.put("rooms",rooms.getText().toString().trim());
            o.put("phone",phone.getText().toString().trim());
            o.put("type",String.valueOf(type.getSelectedItem()));
            o.put("documentType",String.valueOf(documentType.getSelectedItem()));
            o.put("usageType",String.valueOf(usageType.getSelectedItem()));
            o.put("streetStatus",String.valueOf(streetStatus.getSelectedItem()));
            o.put("waterStatus",String.valueOf(waterStatus.getSelectedItem()));
            o.put("electricityStatus",String.valueOf(electricityStatus.getSelectedItem()));
            o.put("gasStatus",String.valueOf(gasStatus.getSelectedItem()));
            o.put("notes",notes.getText().toString().trim());

            JSONArray aPhotos=new JSONArray();

            for(String x:photos) {
                aPhotos.put(x);
            }

            o.put("photos",aPhotos);
            o.put("photo",photos.isEmpty()?"":photos.get(0));
            o.put("updated",System.currentTimeMillis());

        } catch(Exception e) {
            Toast.makeText(this,"خطا در ساخت اطلاعات",
                Toast.LENGTH_SHORT).show();
            return;
        }

        if(index<0)
            PropertyStorage.addProperty(this,o);
        else
            PropertyStorage.updateProperty(this,index,o);

        Toast.makeText(this,"آگهی ذخیره شد",Toast.LENGTH_SHORT).show();
        finish();
    }
}
