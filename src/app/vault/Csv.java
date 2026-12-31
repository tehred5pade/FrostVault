package app.vault;
import java.io.*; import java.util.*; import org.json.*;
class Csv {
 static List<List<String>> parse(String s){List<List<String>> rows=new ArrayList<>();List<String> row=new ArrayList<>();StringBuilder f=new StringBuilder();boolean q=false;
  for(int i=0;i<s.length();i++){char c=s.charAt(i);
   if(q){if(c=='"'){if(i+1<s.length()&&s.charAt(i+1)=='"'){f.append('"');i++;}else q=false;}else f.append(c);}
   else if(c=='"')q=true;else if(c==','){row.add(f.toString());f.setLength(0);}
   else if(c=='\n'){row.add(f.toString());f.setLength(0);rows.add(row);row=new ArrayList<>();}else if(c!='\r')f.append(c);}
  if(f.length()>0||!row.isEmpty()){row.add(f.toString());rows.add(row);}return rows;}
 static int col(List<String> h,String... names){for(String n:names)for(int i=0;i<h.size();i++)if(h.get(i).replace("\uFEFF","").trim().equalsIgnoreCase(n))return i;return -1;}
 static int load(InputStream in)throws Exception{ByteArrayOutputStream o=new ByteArrayOutputStream();byte[] b=new byte[8192];for(int n;(n=in.read(b))>0;)o.write(b,0,n);in.close();
  List<List<String>> r=parse(o.toString("UTF-8"));if(r.isEmpty())throw new IOException("Empty file");List<String> h=r.get(0);
  int u=col(h,"url","login_uri","website","web site","origin"),n=col(h,"username","login_username","user name","login"),p=col(h,"password","login_password"),t=col(h,"name","title");
  if(p<0||(u<0&&t<0))throw new IOException("Unrecognized CSV columns");int count=0;
  for(List<String> x:r.subList(1,r.size())){if(x.size()<=p||x.get(p).isEmpty())continue;
   String url=u>=0&&u<x.size()&&!x.get(u).isEmpty()?x.get(u):t>=0&&t<x.size()?x.get(t):"";
   Store.add(url,n>=0&&n<x.size()?x.get(n):"",x.get(p));count++;}
  return count;}
 static String q(String s){return "\""+s.replace("\"","\"\"")+"\"";}
 static String dump(){StringBuilder s=new StringBuilder("url,username,password\n");
  for(int i=0;i<Store.items.length();i++){JSONObject o=Store.items.optJSONObject(i);s.append(q(o.optString("url"))+","+q(o.optString("user"))+","+q(o.optString("pw"))+"\n");}return s.toString();}
}
