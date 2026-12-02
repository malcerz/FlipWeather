package pl.flipweather;
final class Weather {
 final double now, high, low; final int code; final boolean day;
 Weather(double now,double high,double low,int code,boolean day){if(!Double.isFinite(now)||!Double.isFinite(high)||!Double.isFinite(low))throw new IllegalArgumentException("Brak danych");this.now=now;this.high=high;this.low=low;this.code=code;this.day=day;}
 static String degrees(double t){return Math.round(t)+"°";}
 static String description(int c){switch(c){
 case 0:return "Bezchmurnie";case 1:return "Prawie bezchmurnie";case 2:return "Częściowe zachmurzenie";case 3:return "Pochmurno";case 45:return "Mgła";case 48:return "Mgła osadzająca szadź";case 51:case 53:case 55:return "Mżawka";case 56:case 57:return "Marznąca mżawka";case 61:case 63:case 65:return "Deszcz";case 66:case 67:return "Marznący deszcz";case 71:case 73:case 75:case 77:return "Śnieg";case 80:case 81:case 82:return "Przelotny deszcz";case 85:case 86:return "Przelotny śnieg";case 95:case 96:case 99:return "Burza";default:return "Brak opisu";}}
}