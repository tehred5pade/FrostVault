package app.vault;
import android.app.*; import android.app.assist.AssistStructure; import android.content.*; import android.os.*; import android.service.autofill.*;
import android.view.View; import android.view.autofill.*; import android.widget.RemoteViews; import java.util.*;
public class Fill extends AutofillService {
 static final List<String> BROWSERS=Arrays.asList("com.android.chrome","org.mozilla.firefox","org.mozilla.firefox_beta","org.mozilla.fenix","org.mozilla.focus","io.github.forkmaintainers.iceraven","com.sec.android.app.sbrowser","com.brave.browser","com.microsoft.emmx","com.opera.browser","com.vivaldi.browser","com.duckduckgo.mobile.android");
 AutofillId userId,passId,lastText,named; String namedValue=""; boolean web; String user="",pw="",lastValue="",domain;
 static RemoteViews label(Context c,String s){RemoteViews v=new RemoteViews(c.getPackageName(),c.getResources().getIdentifier("chip","layout",c.getPackageName()));v.setTextViewText(android.R.id.text1,s);return v;}
 void walk(AssistStructure.ViewNode n){
  if(n.getWebDomain()!=null)domain=n.getWebDomain();
  if(n.getAutofillType()==View.AUTOFILL_TYPE_TEXT){
   String h=(Arrays.toString(n.getAutofillHints())+n.getHint()+n.getIdEntry()+(n.getHtmlInfo()==null?"":n.getHtmlInfo().getAttributes())).toLowerCase();
   int v=n.getInputType()&0xfff;String val=n.getAutofillValue()!=null&&n.getAutofillValue().isText()?n.getAutofillValue().getTextValue().toString():"";
   if(v==0x81||v==0xe1||v==0x91||h.contains("password")){if(passId==null){passId=n.getAutofillId();pw=val;userId=lastText;user=lastValue;}}
   else{boolean isUser=h.contains("user")||h.contains("email")||h.contains("e-mail")||h.contains("login")||v==0x21||v==0xd1;
    if(isUser){named=n.getAutofillId();namedValue=val;}
    if(passId==null){lastText=n.getAutofillId();lastValue=val;}}}
  for(int i=0;i<n.getChildCount();i++)walk(n.getChildAt(i));}
 // values carry across screens (username first), field ids come from the newest screen
 String read(List<FillContext> l){user=pw=namedValue="";String pkg="";
  for(FillContext f:l){userId=passId=lastText=named=null;lastValue="";domain=null;String keepPw=pw,keepUser=user;
   AssistStructure s=f.getStructure();for(int i=0;i<s.getWindowNodeCount();i++)walk(s.getWindowNodeAt(i).getRootViewNode());
   if(user.isEmpty())user=!keepUser.isEmpty()?keepUser:namedValue;if(pw.isEmpty())pw=keepPw;
   pkg=s.getActivityComponent().getPackageName();}
  if(passId==null)userId=named;
  // only trust a web domain reported by a known browser
  web=BROWSERS.contains(pkg)&&domain!=null;return web?domain.replaceFirst("^www\\.",""):pkg;}
 public void onFillRequest(FillRequest r,CancellationSignal c,FillCallback cb){
  String host=read(r.getFillContexts());
  if((passId==null&&userId==null)||host.equals(getPackageName())){cb.onSuccess(null);return;}
  Intent i=new Intent(this,Main.class).putExtra("host",host).putExtra("web",web).putExtra("userId",userId).putExtra("passId",passId);
  PendingIntent pi=PendingIntent.getActivity(this,(int)System.nanoTime(),i,PendingIntent.FLAG_CANCEL_CURRENT|33554432);
  AutofillId[] ids=passId==null?new AutofillId[]{userId}:userId==null?new AutofillId[]{passId}:new AutofillId[]{userId,passId};
  SaveInfo.Builder save=passId==null?new SaveInfo.Builder(SaveInfo.SAVE_DATA_TYPE_USERNAME,ids).setFlags(SaveInfo.FLAG_DELAY_SAVE)
   :new SaveInfo.Builder(SaveInfo.SAVE_DATA_TYPE_PASSWORD,new AutofillId[]{passId});
  Dataset.Builder locked=new Dataset.Builder(label(this,"Unlock Frost Vault"));
  for(AutofillId id:ids)locked.setValue(id,null);
  locked.setAuthentication(pi.getIntentSender());
  cb.onSuccess(new FillResponse.Builder().addDataset(locked.build()).setSaveInfo(save.build()).build());}
 public void onSaveRequest(SaveRequest r,SaveCallback cb){
  String host=read(r.getFillContexts());
  if(!pw.isEmpty()){Intent i=new Intent(this,Main.class).putExtra("save",web?"https://"+host:"androidapp://"+host).putExtra("user",user).putExtra("pw",pw);
   cb.onSuccess(PendingIntent.getActivity(this,(int)System.nanoTime(),i,PendingIntent.FLAG_CANCEL_CURRENT|PendingIntent.FLAG_IMMUTABLE).getIntentSender());}
  else cb.onSuccess();}
}
