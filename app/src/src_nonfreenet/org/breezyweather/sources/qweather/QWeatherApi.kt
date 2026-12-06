/*
 * This file is part of Breezy Weather.
 *
 * Breezy Weather is free software: you can redistribute it and/or modify it
 * under the terms of the GNU Lesser General Public License as published by the
 * Free Software Foundation, version 3 of the License.
 *
 * Breezy Weather is distributed in the hope that it will be useful, but
 * WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY
 * or FITNESS FOR A PARTICULAR PURPOSE. See the GNU Lesser General Public
 * License for more details.
 *
 * You should have received a copy of the GNU Lesser General Public License
 * along with Breezy Weather. If not, see <https://www.gnu.org/licenses/>.
 */

package org.breezyweather.sources.qweather

import io.reactivex.rxjava3.core.Observable
import org.breezyweather.sources.qweather.json.QWeatherAirQualityResult
import org.breezyweather.sources.qweather.json.QWeatherAlertResult
import org.breezyweather.sources.qweather.json.QWeatherCurrentResult
import org.breezyweather.sources.qweather.json.QWeatherDailyResult
import org.breezyweather.sources.qweather.json.QWeatherHourlyResult
import org.breezyweather.sources.qweather.json.QWeatherLocationSearchResult
import org.breezyweather.sources.qweather.json.QWeatherMinutelyResult
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * See https://dev.qweather.com/en/docs/api/
 */
interface QWeatherApi {
    @GET("weather/v1/current/{latitude}/{longitude}")
    fun getCurrent(
        @Path("latitude") latitude: Double,
        @Path("longitude") longitude: Double,
        @Query("localTime") localTime: Boolean,
        @Query("lang") lang: String?,
        @Header("X-QW-Api-Key") apiKey: String,
    ): Observable<QWeatherCurrentResult>

    @GET("weather/v1/daily/{latitude}/{longitude}")
    fun getDaily(
        @Path("latitude") latitude: Double,
        @Path("longitude") longitude: Double,
        @Query("days") days: Int,
        @Query("localTime") localTime: Boolean,
        @Query("lang") lang: String?,
        @Header("X-QW-Api-Key") apiKey: String,
    ): Observable<QWeatherDailyResult>

    @GET("weather/v1/hourly/{latitude}/{longitude}")
    fun getHourly(
        @Path("latitude") latitude: Double,
        @Path("longitude") longitude: Double,
        @Query("hours") hours: Int,
        @Query("localTime") localTime: Boolean,
        @Query("lang") lang: String?,
        @Header("X-QW-Api-Key") apiKey: String,
    ): Observable<QWeatherHourlyResult>

    @GET("weatheralert/v1/current/{latitude}/{longitude}")
    fun getAlerts(
        @Path("latitude") latitude: Double,
        @Path("longitude") longitude: Double,
        @Query("localTime") localTime: Boolean,
        @Query("lang") lang: String?,
        @Header("X-QW-Api-Key") apiKey: String,
    ): Observable<QWeatherAlertResult>

    @GET("airquality/v1/current/{latitude}/{longitude}")
    fun getAirQuality(
        @Path("latitude") latitude: Double,
        @Path("longitude") longitude: Double,
        @Query("lang") lang: String?,
        @Header("X-QW-Api-Key") apiKey: String,
    ): Observable<QWeatherAirQualityResult>

    @GET("geo/v2/city/lookup")
    fun getLocationSearch(
        @Query("location") location: String,
        @Query("number") number: Int,
        @Query("lang") lang: String?,
        @Header("X-QW-Api-Key") apiKey: String,
    ): Observable<QWeatherLocationSearchResult>

    /**
     * Minutely precipitation for the next 2 hours; QWeather only provides data for China
     */
    @GET("v7/minutely/5m")
    fun getMinutely(
        @Query("location") location: String,
        @Query("lang") lang: String?,
        @Header("X-QW-Api-Key") apiKey: String,
    ): Observable<QWeatherMinutelyResult>
}
