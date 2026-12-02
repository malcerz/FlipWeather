package pl.flipweather;
interface WeatherProvider { Weather read(double lat,double lon) throws Exception; }
