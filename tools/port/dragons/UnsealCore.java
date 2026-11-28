import java.lang.reflect.*; import java.nio.file.*; import java.util.*;
public class Dump { public static void main(String[] a) throws Exception {
  String ns=a[2];
  byte[] seed=(byte[])Class.forName("pifini20bit.dominanceambitionbookofdragons.entity.genetics.data.GeneticsSequenceData").getMethod("seed").invoke(null);
  byte[] data=Files.readAllBytes(Path.of(a[0]));
  Class<?> st=Class.forName("pifini20bit.dragonslibrary.genetics.core.SequenceStore");
  Method rd=st.getDeclaredMethod("read",byte[].class,byte[].class,String.class); rd.setAccessible(true);
  Object store=rd.invoke(null,data,seed,ns);
  Method paths=st.getDeclaredMethod("paths"); paths.setAccessible(true);
  Method open=st.getDeclaredMethod("open",String.class); open.setAccessible(true);
  Path out=Path.of(a[1]); int n=0; long sz=0;
  for(Object p:(Set<?>)paths.invoke(store)){ String s=(String)p; if(s.contains("..")||s.startsWith("/")) throw new RuntimeException("bad path "+s);
    byte[] b=(byte[])open.invoke(store,s); Path f=out.resolve(s).normalize(); if(!f.startsWith(out)) throw new RuntimeException(s);
    Files.createDirectories(f.getParent()); Files.write(f,b); n++; sz+=b.length; }
  System.out.println(n+" files, "+sz+" bytes");
}}
