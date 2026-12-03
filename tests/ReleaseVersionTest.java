package pl.flipweather;
public class ReleaseVersionTest {
 public static void main(String[] args){
  check("v0.10.0","0.9.9",1);check("v1.0.0","0.99.99",1);check("0.6.0","v0.6.0",0);check("0.5.9","0.6.0",-1);
  for(String s:new String[]{"v0.6","0.6.0-beta","foo","v9999999999.1.1","1.2.3/evil"})if(ReleaseVersion.parse(s)!=null)throw new AssertionError(s);
  System.out.println("ReleaseVersion tests passed");
 }
 private static void check(String a,String b,int expected){if(Integer.signum(ReleaseVersion.parse(a).compareTo(ReleaseVersion.parse(b)))!=expected)throw new AssertionError(a+" vs "+b);}
}