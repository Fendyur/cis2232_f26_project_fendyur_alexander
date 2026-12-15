package ca.hccis.squash.entity;

/**
 * Summary of the days in an Open-Meteo daily forecast (calculated by
 * WeatherForecastBO.calculateSummary): the warmest, coldest and wettest day,
 * the average high, the number of days with a high chance of precipitation and
 * the total precipitation. A day is null when no day had a value for it (for
 * example no day has any precipitation, so there is no wettest day).
 *
 * @author Alexander Fendyur
 * @author Claude (AI)
 * @since 16/12/2026
 */
public class ForecastSummary {

    //Number of days in the forecast
    private int dayCount;

    //Day with the highest maximum temperature
    private DailyForecast warmestDay;

    //Day with the lowest minimum temperature
    private DailyForecast coldestDay;

    //Day with the highest chance of precipitation (then the most precipitation)
    private DailyForecast wettestDay;

    //Average of the daily highs (rounded to 1 decimal), null if there are no highs
    private Double averageHigh;

    //Number of days with a chance of precipitation at or above the threshold (e.g. 50%)
    private int rainyDayCount;
    private int rainyDayThreshold;

    //Total precipitation of all days (rounded to 1 decimal)
    private double totalPrecipitation;

    public int getDayCount() {
        return dayCount;
    }

    public void setDayCount(int dayCount) {
        this.dayCount = dayCount;
    }

    public DailyForecast getWarmestDay() {
        return warmestDay;
    }

    public void setWarmestDay(DailyForecast warmestDay) {
        this.warmestDay = warmestDay;
    }

    public DailyForecast getColdestDay() {
        return coldestDay;
    }

    public void setColdestDay(DailyForecast coldestDay) {
        this.coldestDay = coldestDay;
    }

    public DailyForecast getWettestDay() {
        return wettestDay;
    }

    public void setWettestDay(DailyForecast wettestDay) {
        this.wettestDay = wettestDay;
    }

    public Double getAverageHigh() {
        return averageHigh;
    }

    public void setAverageHigh(Double averageHigh) {
        this.averageHigh = averageHigh;
    }

    public int getRainyDayCount() {
        return rainyDayCount;
    }

    public void setRainyDayCount(int rainyDayCount) {
        this.rainyDayCount = rainyDayCount;
    }

    public int getRainyDayThreshold() {
        return rainyDayThreshold;
    }

    public void setRainyDayThreshold(int rainyDayThreshold) {
        this.rainyDayThreshold = rainyDayThreshold;
    }

    public double getTotalPrecipitation() {
        return totalPrecipitation;
    }

    public void setTotalPrecipitation(double totalPrecipitation) {
        this.totalPrecipitation = totalPrecipitation;
    }

    @Override
    public String toString() {
        return "ForecastSummary{" + "dayCount=" + dayCount + ", warmestDay=" + warmestDay
                + ", coldestDay=" + coldestDay + ", wettestDay=" + wettestDay + ", averageHigh=" + averageHigh
                + ", rainyDayCount=" + rainyDayCount + ", rainyDayThreshold=" + rainyDayThreshold
                + ", totalPrecipitation=" + totalPrecipitation + '}';
    }
}
