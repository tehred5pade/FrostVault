package app.vault;
import android.app.*; import android.content.*; import android.os.*; import android.view.*; import android.widget.*;
import android.graphics.*; import android.graphics.drawable.*; import android.text.*; import android.net.Uri;
import android.hardware.biometrics.BiometricPrompt; import android.view.autofill.*; import android.service.autofill.*;
import android.widget.RemoteViews; import java.io.*; import java.util.*; import org.json.*;
public class Main extends Activity {
 LinearLayout root,list; EditText search; boolean picking,authing;
 int dp(int v){return (int)(v*getResources().getDisplayMetrics().density);}
 public void onCreate(Bundle b){super.onCreate(b);getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);}
 protected void onResume(){super.onResume();if(authing)return;if(Store.key==null)lock();else if(root==null||search==null)home();}
 protected void onStop(){super.onStop();if(!picking&&!isChangingConfigurations()){Store.key=null;Store.items=null;search=null;}}
 // frosted surfaces: translucent, borderless, edge to edge, no ripple circles
 Drawable glass(int alpha){GradientDrawable g=new GradientDrawable();g.setColor(Color.argb(alpha,255,255,255));g.setCornerRadius(dp(18));return g;}
 TextView text(String s,int size){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(Color.WHITE);t.setPadding(dp(16),dp(12),dp(16),dp(12));return t;}
 void put(ViewGroup to,View v){LinearLayout.LayoutParams l=new LinearLayout.LayoutParams(-1,-2);l.setMargins(0,dp(5),0,dp(5));to.addView(v,l);}
 TextView button(String s,Runnable r){TextView t=text(s,16);t.setGravity(Gravity.CENTER);t.setBackground(glass(48));t.setOnClickListener(new View.OnClickListener(){public void onClick(View v){r.run();}});return t;}
 EditText field(String hint,boolean secret){EditText e=new EditText(this);e.setHint(hint);e.setTextColor(Color.WHITE);e.setHintTextColor(0xaaffffff);e.setBackground(glass(34));e.setPadding(dp(16),dp(14),dp(16),dp(14));e.setSingleLine();
  e.setInputType(secret?129:1);e.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);return e;}
 void screen(){root=new LinearLayout(this);root.setOrientation(1);root.setFitsSystemWindows(true);root.setPadding(dp(18),dp(18),dp(18),dp(10));
  root.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{0xff2e2e31,0xff1f1f22,0xff121214}));setContentView(root);
  TextView h=text("Frost Vault",30);h.setTypeface(null,Typeface.BOLD);put(root,h);}
 void toast(String s){Toast.makeText(this,s,1).show();}
 interface Then{void go(char[] pw)throws Exception;}
 void ask(String title,String msg,final boolean confirm,final Then then){
  LinearLayout f=new LinearLayout(this);f.setOrientation(1);f.setPadding(dp(16),dp(8),dp(16),0);
  final EditText a=field("Password",true),c=field("Repeat password",true);put(f,a);if(confirm)put(f,c);
  new AlertDialog.Builder(this).setTitle(title).setMessage(msg).setView(f).setNegativeButton("Cancel",null).setPositiveButton("OK",new DialogInterface.OnClickListener(){public void onClick(DialogInterface x,int y){String v=a.getText().toString();
   if(confirm&&(v.length()<8||!v.equals(c.getText().toString()))){toast("Use 8+ matching characters");return;}
   try{then.go(v.toCharArray());}catch(Exception e){toast("Wrong password or unreadable file");}}}).show();}
 void lock(){screen();search=null;
  final boolean has=Store.p(this).contains("salt");
  if(!has&&Store.p(this).contains("wrap")){put(root,text("Unlock once the old way, then create an app password.",16));put(root,button("Continue",new Runnable(){public void run(){auth(true);}}));return;}
  final EditText a=field(has?"App password":"Create app password (8+ characters)",true),c=field("Repeat password",true);put(root,a);
  if(!has){put(root,c);put(root,text("If you forget this password, it can't be recovered.",13));}
  put(root,button(has?"Unlock":"Create vault",new Runnable(){public void run(){String v=a.getText().toString();
   if(!has&&(v.length()<8||!v.equals(c.getText().toString()))){toast("Use 8+ matching characters");return;}
   try{if(has)Store.unlock(Main.this,v.toCharArray());else Store.setPassword(Main.this,v.toCharArray());opened();}catch(Exception e){toast("Wrong password");}}}));
  if(Store.p(this).contains("bio")){put(root,button("Use fingerprint",new Runnable(){public void run(){auth(false);}}));auth(false);}}
 void auth(final boolean old){authing=true;BiometricPrompt.Builder b=new BiometricPrompt.Builder(this).setTitle("Unlock Frost Vault");
  if(old)b.setAllowedAuthenticators(15|32768);else b.setAllowedAuthenticators(15).setNegativeButton("Use app password",getMainExecutor(),new DialogInterface.OnClickListener(){public void onClick(DialogInterface x,int y){authing=false;}});
  b.build().authenticate(new CancellationSignal(),getMainExecutor(),new BiometricPrompt.AuthenticationCallback(){
   public void onAuthenticationError(int code,CharSequence m){authing=false;}
   public void onAuthenticationSucceeded(BiometricPrompt.AuthenticationResult r){authing=false;try{
     Store.key=Store.open(old?Store.device():Store.bio(false),Store.p(Main.this).getString(old?"wrap":"bio",null));Store.load(Main.this);
     if(old)ask("Create app password","This replaces your phone lock for this vault.",true,new Then(){public void go(char[] pw)throws Exception{Store.setPassword(Main.this,pw);opened();}});else opened();
    }catch(Exception e){if(!old)Store.p(Main.this).edit().remove("bio").commit();toast("Use your app password");}}});}
 void enableBio(){try{Store.bio(true);}catch(Exception e){toast("Add a fingerprint in phone settings first");return;}
  authing=true;new BiometricPrompt.Builder(this).setTitle("Turn on fingerprint").setAllowedAuthenticators(15).setNegativeButton("Cancel",getMainExecutor(),new DialogInterface.OnClickListener(){public void onClick(DialogInterface x,int y){authing=false;}}).build()
  .authenticate(new CancellationSignal(),getMainExecutor(),new BiometricPrompt.AuthenticationCallback(){
   public void onAuthenticationError(int code,CharSequence m){authing=false;}
   public void onAuthenticationSucceeded(BiometricPrompt.AuthenticationResult r){authing=false;try{Store.p(Main.this).edit().putString("bio",Store.seal(Store.bio(false),Store.key)).commit();toast("Fingerprint on");}catch(Exception e){toast("Could not turn on fingerprint");}}});}
 void changePassword(){ask("Current password","",false,new Then(){public void go(char[] old)throws Exception{Store.unlock(Main.this,old);
   ask("New password","Older backups keep their old password.",true,new Then(){public void go(char[] pw)throws Exception{Store.setPassword(Main.this,pw);toast("Password changed");}});}});}
 void opened(){String u=getIntent().getStringExtra("save");
  if(u!=null){Store.add(u,getIntent().getStringExtra("user"),getIntent().getStringExtra("pw"));Store.save(this);toast("Saved");finish();return;}
  home();}
 void home(){screen();boolean fill=getIntent().hasExtra("passId");
  search=field("Search websites",false);put(root,search);
  if(fill){put(root,text("Tap a login to fill. Search to see others.",13));}
  else{LinearLayout row=new LinearLayout(this);String[] n={"Add","Import","Export","Autofill"};
   Runnable[] r={new Runnable(){public void run(){edit(-1);}},new Runnable(){public void run(){importFile();}},new Runnable(){public void run(){exportWarn();}},new Runnable(){public void run(){startActivity(new Intent(android.provider.Settings.ACTION_REQUEST_SET_AUTOFILL_SERVICE,Uri.parse("package:app.vault")));}}};
   for(int i=0;i<4;i++){LinearLayout.LayoutParams l=new LinearLayout.LayoutParams(0,-2,1);l.setMargins(dp(3),0,dp(3),0);row.addView(button(n[i],r[i]),l);}put(root,row);LinearLayout two=new LinearLayout(this);String[] m={"Change password","Fingerprint"};Runnable[] q={new Runnable(){public void run(){changePassword();}},new Runnable(){public void run(){enableBio();}}};
   for(int i=0;i<2;i++){LinearLayout.LayoutParams l=new LinearLayout.LayoutParams(0,-2,1);l.setMargins(dp(3),0,dp(3),0);two.addView(button(m[i],q[i]),l);}put(root,two);}
  ScrollView sv=new ScrollView(this);list=new LinearLayout(this);list.setOrientation(1);sv.addView(list);put(root,sv);
  search.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence s,int a,int b,int c){}public void onTextChanged(CharSequence s,int a,int b,int c){}public void afterTextChanged(Editable e){fillList();}});fillList();}
 boolean match(JSONObject o){String h=getIntent().getStringExtra("host"),site=Store.host(o.optString("url")).toLowerCase();
  return o.optString("apps").contains("|"+h+"|")||site.equals(h.toLowerCase())||(site.contains(".")&&h.toLowerCase().endsWith("."+site));}
 void fillList(){list.removeAllViews();String q=search.getText().toString().toLowerCase();int shown=0;
  boolean only=false;if(getIntent().hasExtra("passId")&&q.isEmpty())for(int i=0;i<Store.items.length();i++)only|=match(Store.items.optJSONObject(i));
  for(int i=0;i<Store.items.length()&&shown<150;i++){JSONObject o=Store.items.optJSONObject(i);if(only?!match(o):!o.optString("url").toLowerCase().contains(q))continue;shown++;final int at=i;
   TextView t=button(Store.host(o.optString("url"))+"\n"+o.optString("user")+"\n••••••••",new Runnable(){public void run(){if(getIntent().hasExtra("passId"))give(o);else edit(at);}});t.setGravity(Gravity.START);put(list,t);}
  if(shown==0)put(list,text("No logins found",15));}
 void give(JSONObject o){Dataset.Builder d=new Dataset.Builder();RemoteViews v=Fill.label(this,o.optString("user"));
  // remember which login was picked for an app (never for websites)
  if(!getIntent().getBooleanExtra("web",false)&&!match(o)){try{o.put("apps",o.optString("apps")+"|"+getIntent().getStringExtra("host")+"|");Store.save(this);}catch(JSONException e){}}
  AutofillId u=getIntent().getParcelableExtra("userId"),p=getIntent().getParcelableExtra("passId");
  if(u!=null)d.setValue(u,AutofillValue.forText(o.optString("user")),v);if(p!=null)d.setValue(p,AutofillValue.forText(o.optString("pw")),v);
  setResult(RESULT_OK,new Intent().putExtra(AutofillManager.EXTRA_AUTHENTICATION_RESULT,d.build()));finish();}
 void edit(int i){JSONObject o=i<0?new JSONObject():Store.items.optJSONObject(i);
  LinearLayout f=new LinearLayout(this);f.setOrientation(1);f.setPadding(dp(16),dp(8),dp(16),0);
  EditText w=field("Website",false),u=field("Username",false),p=field("Password",true);w.setText(o.optString("url"));u.setText(o.optString("user"));p.setText(o.optString("pw"));put(f,w);put(f,u);put(f,p);
  AlertDialog.Builder d=new AlertDialog.Builder(this).setView(f).setPositiveButton("Save",new DialogInterface.OnClickListener(){public void onClick(DialogInterface x,int y){if(i<0)Store.add(w.getText().toString(),u.getText().toString(),p.getText().toString());else try{o.put("url",w.getText().toString()).put("user",u.getText().toString()).put("pw",p.getText().toString());}catch(JSONException e){}Store.save(Main.this);fillList();}});
  if(i>=0){d.setNeutralButton("Delete",new DialogInterface.OnClickListener(){public void onClick(DialogInterface x,int y){Store.items.remove(i);Store.save(Main.this);fillList();}});
   d.setNegativeButton("Copy password",new DialogInterface.OnClickListener(){public void onClick(DialogInterface x,int y){ClipData c=ClipData.newPlainText("password",o.optString("pw"));PersistableBundle e=new PersistableBundle();e.putBoolean("android.content.extra.IS_SENSITIVE",true);c.getDescription().setExtras(e);getSystemService(android.content.ClipboardManager.class).setPrimaryClip(c);}});}
  d.show();}
 void importFile(){new AlertDialog.Builder(this).setTitle("Import").setMessage("Exported password files are NOT encrypted. Delete the file as soon as the import finishes, including from Downloads and Trash.")
  .setPositiveButton("Choose file",new DialogInterface.OnClickListener(){public void onClick(DialogInterface x,int y){picking=true;startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"),1);}}).setNegativeButton("Cancel",null).show();}
 byte[] pending;
 void save(String name){picking=true;startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT).setType("application/octet-stream").putExtra(Intent.EXTRA_TITLE,name),2);}
 void exportWarn(){new AlertDialog.Builder(this).setTitle("Export").setItems(new String[]{"Encrypted backup (recommended)","Plain CSV for other apps"},new DialogInterface.OnClickListener(){public void onClick(DialogInterface x,int y){
   if(y==0)ask("Backup password","You'll need it to import. Delete the file once it's no longer needed.",true,new Then(){public void go(char[] pw)throws Exception{pending=Store.backup(pw).getBytes("UTF-8");save("passwords.fvault");}});
   else ask("Enter app password","This file shows every password in plain text. Delete it as soon as possible.",false,new Then(){public void go(char[] pw)throws Exception{Store.unlock(Main.this,pw);pending=Csv.dump().getBytes("UTF-8");save("passwords.csv");}});}}).show();}
 void imported(int n){Store.save(this);home();new AlertDialog.Builder(this).setTitle("Imported "+n+" logins").setMessage("Now delete the imported file as soon as possible.").setPositiveButton("OK",null).show();}
 @Override public void setContentView(View v){super.setContentView(v);}
 protected void onPostResume(){super.onPostResume();}
 protected void onActivityResult(int req,int res,Intent d){picking=false;if(res!=RESULT_OK||d==null||Store.key==null)return;
  try{if(req==1){InputStream in=getContentResolver().openInputStream(d.getData());ByteArrayOutputStream o=new ByteArrayOutputStream();byte[] b=new byte[8192];for(int n;(n=in.read(b))>0;)o.write(b,0,n);in.close();
     final String f=o.toString("UTF-8");
     if(f.startsWith("FV1:"))ask("Backup password","Enter the password used for this backup.",false,new Then(){public void go(char[] pw)throws Exception{imported(Store.restore(f,pw));}});
     else imported(Csv.load(new ByteArrayInputStream(o.toByteArray())));}
   else if(pending!=null){try(OutputStream o=getContentResolver().openOutputStream(d.getData())){o.write(pending);}pending=null;toast("Exported. Delete this file when you're done with it.");}
  }catch(Exception e){toast("Failed: "+e.getMessage());}}
}
