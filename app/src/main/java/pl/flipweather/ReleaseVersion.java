package pl.flipweather;
final class ReleaseVersion implements Comparable<ReleaseVersion>{
 private final int[] p;
 private ReleaseVersion(int[] p){this.p=p;}
 static ReleaseVersion parse(String s){
  if(s==null||!s.matches("v?[0-9]{1,9}\\.[0-9]{1,9}\\.[0-9]{1,9}"))return null;
  String[] a=s.replaceFirst("^v","").split("\\.");
  return new ReleaseVersion(new int[]{Integer.parseInt(a[0]),Integer.parseInt(a[1]),Integer.parseInt(a[2])});
 }
 public int compareTo(ReleaseVersion v){for(int i=0;i<3;i++){int c=Integer.compare(p[i],v.p[i]);if(c!=0)return c;}return 0;}
 public String toString(){return p[0]+"."+p[1]+"."+p[2];}
}