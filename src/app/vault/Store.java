package app.vault;
import android.content.*; import android.security.keystore.*; import android.util.Base64;
import java.security.*; import javax.crypto.*; import javax.crypto.spec.*; import org.json.*;
/** Vault: random data key, wrapped by a Keystore key (device lock) or a PBKDF2 password key. */
class Store {
 static byte[] key; static JSONArray items;
 static SharedPreferences p(Context c){return c.getSharedPreferences("v",0);}
 static byte[] b(String s){return Base64.decode(s,2);} static String s(byte[] b){return Base64.encodeToString(b,2);}
 static String seal(SecretKey k,byte[] data)throws Exception{Cipher c=Cipher.getInstance("AES/GCM/NoPadding");c.init(1,k);return s(c.getIV())+":"+s(c.doFinal(data));}
 static byte[] open(SecretKey k,String t)throws Exception{String[] a=t.split(":");Cipher c=Cipher.getInstance("AES/GCM/NoPadding");c.init(2,k,new GCMParameterSpec(128,b(a[0])));return c.doFinal(b(a[1]));}
 static SecretKey device()throws Exception{
  KeyStore ks=KeyStore.getInstance("AndroidKeyStore");ks.load(null);
  if(!ks.containsAlias("k")){KeyGenerator g=KeyGenerator.getInstance("AES","AndroidKeyStore");
   g.init(new KeyGenParameterSpec.Builder("k",3).setBlockModes("GCM").setEncryptionPaddings("NoPadding").setUserAuthenticationRequired(true)
    .setUserAuthenticationParameters(30,KeyProperties.AUTH_BIOMETRIC_STRONG|KeyProperties.AUTH_DEVICE_CREDENTIAL).build());g.generateKey();}
  return (SecretKey)ks.getKey("k",null);}
 static SecretKey pass(Context c,char[] pw)throws Exception{
  if(!p(c).contains("salt")){byte[] n=new byte[16];new SecureRandom().nextBytes(n);p(c).edit().putString("salt",s(n)).commit();}
  return new SecretKeySpec(SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(new PBEKeySpec(pw,b(p(c).getString("salt","")),600000,256)).getEncoded(),"AES");}
 static byte[] rnd(int n){byte[] x=new byte[n];new SecureRandom().nextBytes(x);return x;}
 static SecretKey derive(char[] pw,byte[] salt)throws Exception{return new SecretKeySpec(SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(new PBEKeySpec(pw,salt,600000,256)).getEncoded(),"AES");}
 static void load(Context c)throws Exception{String d=p(c).getString("data",null);items=d==null?new JSONArray():new JSONArray(new String(open(new SecretKeySpec(key,"AES"),d),"UTF-8"));}
 static void unlock(Context c,char[] pw)throws Exception{key=open(derive(pw,b(p(c).getString("salt",""))),p(c).getString("wrap",null));load(c);}
 /** Creates the vault, or rewraps the existing data key under a new password. */
 static void setPassword(Context c,char[] pw)throws Exception{if(key==null){key=rnd(32);items=new JSONArray();}byte[] salt=rnd(16);
  p(c).edit().putString("salt",s(salt)).putString("wrap",seal(derive(pw,salt),key)).commit();}
 static SecretKey bio(boolean fresh)throws Exception{KeyStore ks=KeyStore.getInstance("AndroidKeyStore");ks.load(null);
  if(fresh){KeyGenerator g=KeyGenerator.getInstance("AES","AndroidKeyStore");
   g.init(new KeyGenParameterSpec.Builder("b",3).setBlockModes("GCM").setEncryptionPaddings("NoPadding").setUserAuthenticationRequired(true).setUserAuthenticationParameters(30,KeyProperties.AUTH_BIOMETRIC_STRONG).build());g.generateKey();}
  return (SecretKey)ks.getKey("b",null);}
 static String backup(char[] pw)throws Exception{byte[] salt=rnd(16);return "FV1:"+s(salt)+":"+seal(derive(pw,salt),items.toString().getBytes("UTF-8"));}
 static int restore(String file,char[] pw)throws Exception{String[] a=file.trim().split(":",3);JSONArray x=new JSONArray(new String(open(derive(pw,b(a[1])),a[2]),"UTF-8"));
  for(int i=0;i<x.length();i++){JSONObject o=x.getJSONObject(i);add(o.optString("url"),o.optString("user"),o.optString("pw"));}return x.length();}
 static void save(Context c){try{p(c).edit().putString("data",seal(new SecretKeySpec(key,"AES"),items.toString().getBytes("UTF-8"))).commit();}catch(Exception e){throw new RuntimeException(e);}}
 static void add(String url,String user,String pw){
  for(int i=0;i<items.length();i++){JSONObject o=items.optJSONObject(i);if(o.optString("url").equals(url)&&o.optString("user").equals(user)){try{o.put("pw",pw);}catch(JSONException e){}return;}}
  try{items.put(new JSONObject().put("url",url).put("user",user).put("pw",pw));}catch(JSONException e){}}
 static String host(String u){
  if(u.startsWith("android")){return u.substring(u.lastIndexOf('@')+1).replace("androidapp://","").replace("/","");}
  String h=android.net.Uri.parse(u.contains("://")?u:"https://"+u).getHost();return h==null?u:h.replaceFirst("^www\\.","");}
}
