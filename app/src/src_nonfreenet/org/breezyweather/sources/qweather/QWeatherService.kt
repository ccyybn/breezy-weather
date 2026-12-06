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

import android.content.Context
import android.graphics.Color
import androidx.annotation.ColorInt
import androidx.compose.ui.text.input.KeyboardType
import breezyweather.domain.location.model.Location
import breezyweather.domain.location.model.LocationAddressInfo
import breezyweather.domain.source.SourceFeature
import breezyweather.domain.weather.model.AirQuality
import breezyweather.domain.weather.model.Alert
import breezyweather.domain.weather.model.DailyCloudCover
import breezyweather.domain.weather.model.DailyRelativeHumidity
import breezyweather.domain.weather.model.Minutely
import breezyweather.domain.weather.model.Precipitation
import breezyweather.domain.weather.model.PrecipitationProbability
import breezyweather.domain.weather.model.UV
import breezyweather.domain.weather.model.Wind
import breezyweather.domain.weather.reference.AlertSeverity
import breezyweather.domain.weather.reference.WeatherCode
import breezyweather.domain.weather.wrappers.AirQualityWrapper
import breezyweather.domain.weather.wrappers.CurrentWrapper
import breezyweather.domain.weather.wrappers.DailyWrapper
import breezyweather.domain.weather.wrappers.HalfDayWrapper
import breezyweather.domain.weather.wrappers.HourlyWrapper
import breezyweather.domain.weather.wrappers.TemperatureWrapper
import breezyweather.domain.weather.wrappers.WeatherWrapper
import dagger.hilt.android.qualifiers.ApplicationContext
import io.reactivex.rxjava3.core.Observable
import org.breezyweather.R
import org.breezyweather.common.extensions.currentLocale
import org.breezyweather.common.preference.EditTextPreference
import org.breezyweather.common.preference.Preference
import org.breezyweather.domain.settings.SourceConfigStore
import org.breezyweather.sources.naturalearth.NaturalEarthService
import org.breezyweather.sources.qweather.json.QWeatherAirQualityResult
import org.breezyweather.sources.qweather.json.QWeatherAlert
import org.breezyweather.sources.qweather.json.QWeatherAlertColor
import org.breezyweather.sources.qweather.json.QWeatherAlertResult
import org.breezyweather.sources.qweather.json.QWeatherCurrentResult
import org.breezyweather.sources.qweather.json.QWeatherDailyResult
import org.breezyweather.sources.qweather.json.QWeatherForecastPeriod
import org.breezyweather.sources.qweather.json.QWeatherHourly
import org.breezyweather.sources.qweather.json.QWeatherHourlyResult
import org.breezyweather.sources.qweather.json.QWeatherMinutelyResult
import org.breezyweather.sources.qweather.json.QWeatherUnitValue
import org.breezyweather.unit.distance.Distance
import org.breezyweather.unit.distance.Distance.Companion.kilometers
import org.breezyweather.unit.distance.Distance.Companion.meters
import org.breezyweather.unit.distance.Distance.Companion.miles
import org.breezyweather.unit.pollutant.PollutantConcentration
import org.breezyweather.unit.pollutant.PollutantConcentration.Companion.microgramsPerCubicMeter
import org.breezyweather.unit.pollutant.PollutantConcentration.Companion.milligramsPerCubicMeter
import org.breezyweather.unit.precipitation.Precipitation.Companion.centimeters
import org.breezyweather.unit.precipitation.Precipitation.Companion.inches
import org.breezyweather.unit.precipitation.Precipitation.Companion.millimeters
import org.breezyweather.unit.pressure.Pressure
import org.breezyweather.unit.pressure.Pressure.Companion.hectopascals
import org.breezyweather.unit.pressure.Pressure.Companion.pascals
import org.breezyweather.unit.ratio.Ratio.Companion.fraction
import org.breezyweather.unit.speed.Speed
import org.breezyweather.unit.speed.Speed.Companion.kilometersPerHour
import org.breezyweather.unit.speed.Speed.Companion.metersPerSecond
import org.breezyweather.unit.speed.Speed.Companion.milesPerHour
import org.breezyweather.unit.temperature.Temperature
import org.breezyweather.unit.temperature.Temperature.Companion.celsius
import org.breezyweather.unit.temperature.Temperature.Companion.fahrenheit
import retrofit2.HttpException
import retrofit2.Retrofit
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.Objects
import javax.inject.Inject
import javax.inject.Named
import org.breezyweather.unit.precipitation.Precipitation as PrecipitationUnit

class QWeatherService @Inject constructor(
    @ApplicationContext context: Context,
    @Named("JsonClient") client: Retrofit.Builder,
    private val naturalEarthService: NaturalEarthService,
) : QWeatherServiceStub() {

    override val privacyPolicyUrl = "https://staticpages.qweather.com/en/legal/privacy.html"

    private val mApi by lazy {
        client
            .baseUrl(baseUrl)
            .build()
            .create(QWeatherApi::class.java)
    }

    override val attributionLinks = mapOf(
        name to "https://www.qweather.com/"
    )

    override fun requestWeather(
        context: Context,
        location: Location,
        requestedFeatures: List<SourceFeature>,
    ): Observable<WeatherWrapper> {
        val apiKey = apikey
        val languageCode = getLanguageCode(context.currentLocale)
        val failedFeatures = mutableMapOf<SourceFeature, Throwable>()

        val current = if (SourceFeature.CURRENT in requestedFeatures) {
            mApi.getCurrent(
                location.latitude,
                location.longitude,
                localTime = true,
                lang = languageCode,
                apiKey = apiKey
            ).onErrorResumeNext {
                failedFeatures[SourceFeature.CURRENT] = it
                Observable.just(QWeatherCurrentResult())
            }
        } else {
            Observable.just(QWeatherCurrentResult())
        }

        val forecast = if (SourceFeature.FORECAST in requestedFeatures) {
            Observable.zip(
                mApi.getDaily(
                    location.latitude,
                    location.longitude,
                    days = QWEATHER_DAILY_DAYS,
                    localTime = true,
                    lang = languageCode,
                    apiKey = apiKey
                ).onErrorResumeNext {
                    failedFeatures[SourceFeature.FORECAST] = it
                    Observable.just(QWeatherDailyResult())
                },
                mApi.getHourly(
                    location.latitude,
                    location.longitude,
                    hours = QWEATHER_HOURLY_HOURS,
                    localTime = true,
                    lang = languageCode,
                    apiKey = apiKey
                ).onErrorResumeNext {
                    failedFeatures[SourceFeature.FORECAST] = it
                    Observable.just(QWeatherHourlyResult())
                }
            ) { daily, hourly -> Pair(daily, hourly) }
        } else {
            Observable.just(Pair(QWeatherDailyResult(), QWeatherHourlyResult()))
        }

        val alerts = if (SourceFeature.ALERT in requestedFeatures) {
            mApi.getAlerts(
                location.latitude,
                location.longitude,
                localTime = true,
                lang = languageCode,
                apiKey = apiKey
            ).onErrorResumeNext {
                failedFeatures[SourceFeature.ALERT] = it
                Observable.just(QWeatherAlertResult())
            }
        } else {
            Observable.just(QWeatherAlertResult())
        }

        val airQuality = if (SourceFeature.AIR_QUALITY in requestedFeatures) {
            mApi.getAirQuality(
                location.latitude,
                location.longitude,
                lang = languageCode,
                apiKey = apiKey
            ).onErrorResumeNext {
                failedFeatures[SourceFeature.AIR_QUALITY] = it
                Observable.just(QWeatherAirQualityResult())
            }
        } else {
            Observable.just(QWeatherAirQualityResult())
        }

        val minutely = if (SourceFeature.MINUTELY in requestedFeatures) {
            mApi.getMinutely(
                location = formatLocation(location),
                lang = languageCode,
                apiKey = apiKey
            ).onErrorResumeNext { throwable ->
                // QWeather returns HTTP 400 with a "data-not-available" error outside China,
                // which just means there is no nowcasting data for this location.
                val isDataNotAvailable = runCatching {
                    val httpException = throwable as? HttpException ?: return@runCatching false
                    httpException.code() == 400 &&
                        httpException.response()?.errorBody()?.string()
                            ?.contains("data-not-available", ignoreCase = true) == true
                }.getOrDefault(false)
                if (!isDataNotAvailable) {
                    failedFeatures[SourceFeature.MINUTELY] = throwable
                }
                Observable.just(QWeatherMinutelyResult())
            }
        } else {
            Observable.just(QWeatherMinutelyResult())
        }

        return Observable.zip(current, forecast, alerts, airQuality, minutely) {
                currentResult: QWeatherCurrentResult,
                forecastResult: Pair<QWeatherDailyResult, QWeatherHourlyResult>,
                alertResult: QWeatherAlertResult,
                airQualityResult: QWeatherAirQualityResult,
                minutelyResult: QWeatherMinutelyResult,
            ->
            WeatherWrapper(
                dailyForecast = if (SourceFeature.FORECAST in requestedFeatures) {
                    getDailyList(forecastResult.first, location)
                } else {
                    null
                },
                hourlyForecast = if (SourceFeature.FORECAST in requestedFeatures) {
                    getHourlyList(forecastResult.second, location)
                } else {
                    null
                },
                current = if (SourceFeature.CURRENT in requestedFeatures) {
                    getCurrent(currentResult)?.copy(
                        hourlyForecast = minutelyResult.summary?.ifEmpty { null }
                    )
                } else {
                    null
                },
                alertList = if (SourceFeature.ALERT in requestedFeatures) {
                    getAlertList(alertResult, location)
                } else {
                    null
                },
                airQuality = if (SourceFeature.AIR_QUALITY in requestedFeatures) {
                    getAirQuality(airQualityResult)
                } else {
                    null
                },
                minutelyForecast = if (SourceFeature.MINUTELY in requestedFeatures) {
                    getMinutelyList(minutelyResult, location)
                } else {
                    null
                },
                failedFeatures = failedFeatures
            )
        }
    }

    override fun requestLocationSearch(
        context: Context,
        query: String,
    ): Observable<List<LocationAddressInfo>> {
        return mApi.getLocationSearch(
            location = query,
            number = QWEATHER_LOCATION_SEARCH_RESULTS,
            lang = getLanguageCode(context.currentLocale),
            apiKey = apikey
        ).flatMap { result ->
            Observable.fromIterable(result.location.orEmpty())
                .concatMap { location ->
                    val latitude = location.lat?.toDoubleOrNull()
                    val longitude = location.lon?.toDoubleOrNull()
                    if (latitude == null || longitude == null) {
                        Observable.empty<LocationAddressInfo>()
                    } else {
                        // The GeoAPI response has no ISO country code, so resolve it from offline Natural Earth data
                        naturalEarthService.requestNearestLocation(context, latitude, longitude)
                            .flatMapIterable { it }
                            .take(1)
                            .flatMap { countryInfo ->
                                if (countryInfo.countryCode.isEmpty()) {
                                    Observable.empty<LocationAddressInfo>()
                                } else {
                                    Observable.just(
                                        LocationAddressInfo(
                                            latitude = latitude,
                                            longitude = longitude,
                                            timeZoneId = location.tz,
                                            country = location.country,
                                            countryCode = countryInfo.countryCode,
                                            admin1 = location.adm1,
                                            admin2 = location.adm2,
                                            city = location.name,
                                            cityCode = location.id
                                        )
                                    )
                                }
                            }
                    }
                }
                .toList()
                .toObservable()
        }
    }

    private fun getCurrent(result: QWeatherCurrentResult): CurrentWrapper? {
        if (result.validTime == null && result.condition == null && result.temperature == null) {
            return null
        }
        return CurrentWrapper(
            weatherText = result.condition?.text,
            weatherCode = getWeatherCode(result.condition?.code),
            temperature = TemperatureWrapper(
                temperature = result.temperature.toTemperature(),
                feelsLike = result.feelsLike.toTemperature()
            ),
            wind = getWind(result.wind?.direction?.degree, result.wind?.speed, result.windGust),
            uV = result.uvIndex?.let { UV(index = it) },
            relativeHumidity = result.humidity?.fraction,
            dewPoint = result.dewPoint.toTemperature(),
            pressure = result.pressure.toPressure(),
            cloudCover = result.cloudCover?.fraction,
            visibility = result.visibility.toDistance()
        )
    }

    private fun getDailyList(
        result: QWeatherDailyResult,
        location: Location,
    ): List<DailyWrapper> {
        return result.days?.mapNotNull { daily ->
            val date = daily.forecastStartTime.toDate(location) ?: return@mapNotNull null
            DailyWrapper(
                date = date,
                day = daily.daytime?.toHalfDayWrapper(daily.temperatureMax),
                night = daily.nighttime?.toHalfDayWrapper(daily.temperatureMin),
                uV = daily.uvIndexMax?.let { UV(index = it) },
                relativeHumidity = DailyRelativeHumidity(
                    average = average(daily.daytime?.humidity, daily.nighttime?.humidity)?.fraction
                ),
                cloudCover = DailyCloudCover(
                    average = average(daily.daytime?.cloudCover, daily.nighttime?.cloudCover)?.fraction
                )
            )
        } ?: emptyList()
    }

    private fun QWeatherForecastPeriod.toHalfDayWrapper(
        temperature: QWeatherUnitValue?,
    ): HalfDayWrapper {
        return HalfDayWrapper(
            weatherText = condition?.text,
            weatherCode = getWeatherCode(condition?.code),
            temperature = TemperatureWrapper(temperature = temperature.toTemperature()),
            precipitation = precipitation?.amount.toPrecipitation()?.let {
                Precipitation(total = it)
            },
            precipitationProbability = precipitation?.probability?.fraction?.let {
                PrecipitationProbability(total = it)
            },
            wind = getWind(wind?.direction?.degree, wind?.speed, windGustMax)
        )
    }

    private fun getHourlyList(
        result: QWeatherHourlyResult,
        location: Location,
    ): List<HourlyWrapper> {
        return result.hours?.mapNotNull { hourly: QWeatherHourly ->
            val date = hourly.forecastTime.toDate(location) ?: return@mapNotNull null
            HourlyWrapper(
                date = date,
                weatherText = hourly.condition?.text,
                weatherCode = getWeatherCode(hourly.condition?.code),
                temperature = TemperatureWrapper(
                    temperature = hourly.temperature.toTemperature(),
                    feelsLike = hourly.feelsLike.toTemperature()
                ),
                precipitation = hourly.precipitation?.amount.toPrecipitation()?.let {
                    Precipitation(total = it)
                },
                precipitationProbability = hourly.precipitation?.probability?.fraction?.let {
                    PrecipitationProbability(total = it)
                },
                wind = getWind(hourly.wind?.direction?.degree, hourly.wind?.speed, hourly.windGust),
                uV = hourly.uvIndex?.let { UV(index = it) },
                relativeHumidity = hourly.humidity?.fraction,
                dewPoint = hourly.dewPoint.toTemperature(),
                pressure = hourly.pressure.toPressure(),
                cloudCover = hourly.cloudCover?.fraction,
                visibility = hourly.visibility.toDistance()
            )
        } ?: emptyList()
    }

    private fun getAlertList(
        result: QWeatherAlertResult,
        location: Location,
    ): List<Alert>? {
        return result.alerts?.mapNotNull { alert: QWeatherAlert ->
            if (alert.messageType?.code == "cancel") return@mapNotNull null

            val severity = getAlertSeverity(alert.severity)
            Alert(
                alertId = alert.id ?: Objects.hash(alert.headline, alert.issuedTime).toString(),
                startDate = (alert.onsetTime ?: alert.effectiveTime ?: alert.issuedTime).toDate(location),
                endDate = alert.expireTime.toDate(location),
                headline = alert.headline ?: alert.eventType?.name,
                description = alert.description,
                instruction = alert.instruction,
                source = alert.senderName ?: name,
                severity = severity,
                color = alert.color?.toColor() ?: Alert.colorFromSeverity(severity)
            )
        }?.ifEmpty { null }
    }

    private fun getMinutelyList(
        result: QWeatherMinutelyResult,
        location: Location,
    ): List<Minutely>? {
        return result.minutely?.mapNotNull { minutely ->
            val date = minutely.fxTime.toDate(location) ?: return@mapNotNull null
            Minutely(
                date = date,
                minuteInterval = 5,
                // QWeather returns accumulated precipitation over 5 minutes, convert it to mm/h
                precipitationIntensity = minutely.precip?.toDoubleOrNull()?.times(12)?.millimeters
            )
        }?.ifEmpty { null }
    }

    private fun formatLocation(location: Location): String {
        return String.format(Locale.US, "%.2f,%.2f", location.longitude, location.latitude)
    }

    private fun getAirQuality(result: QWeatherAirQualityResult): AirQualityWrapper? {
        val pollutants = result.pollutants ?: return null
        val airQuality = AirQuality(
            pM25 = pollutants.firstOrNull { it.code == "pm2p5" }
                ?.let { it.concentration.toPollutantConcentration(it.code) },
            pM10 = pollutants.firstOrNull { it.code == "pm10" }
                ?.let { it.concentration.toPollutantConcentration(it.code) },
            sO2 = pollutants.firstOrNull { it.code == "so2" }
                ?.let { it.concentration.toPollutantConcentration(it.code) },
            nO2 = pollutants.firstOrNull { it.code == "no2" }
                ?.let { it.concentration.toPollutantConcentration(it.code) },
            o3 = pollutants.firstOrNull { it.code == "o3" }
                ?.let { it.concentration.toPollutantConcentration(it.code) },
            cO = pollutants.firstOrNull { it.code == "co" }
                ?.let { it.concentration.toPollutantConcentration(it.code) }
        )
        return if (airQuality.isValid) AirQualityWrapper(current = airQuality) else null
    }

    private fun getWind(
        degree: Double?,
        speed: QWeatherUnitValue?,
        gusts: QWeatherUnitValue?,
    ): Wind? {
        if (degree == null && speed?.value == null) return null
        return Wind(
            degree = degree,
            speed = speed.toSpeed(),
            gusts = gusts.toSpeed()
        )
    }

    private fun getAlertSeverity(severity: String?): AlertSeverity {
        return when (severity?.lowercase()) {
            "extreme" -> AlertSeverity.EXTREME
            "severe" -> AlertSeverity.SEVERE
            "moderate" -> AlertSeverity.MODERATE
            "minor" -> AlertSeverity.MINOR
            else -> AlertSeverity.UNKNOWN
        }
    }

    @ColorInt
    private fun QWeatherAlertColor.toColor(): Int? {
        val red = red ?: return null
        val green = green ?: return null
        val blue = blue ?: return null
        return Color.rgb(
            red.coerceIn(0, 255),
            green.coerceIn(0, 255),
            blue.coerceIn(0, 255)
        )
    }

    private fun getWeatherCode(icon: String?): WeatherCode? {
        return when (icon) {
            null -> null
            "100", "150" -> WeatherCode.CLEAR
            "101", "102", "103", "151", "152", "153" -> WeatherCode.PARTLY_CLOUDY
            "104" -> WeatherCode.CLOUDY
            "302", "303" -> WeatherCode.THUNDERSTORM
            "304" -> WeatherCode.HAIL
            "300", "301", "305", "306", "307", "308", "309", "310", "311", "312", "313", "314", "315", "316",
            "317", "318", "350", "351", "399",
            -> WeatherCode.RAIN
            "400", "401", "402", "403", "407", "408", "409", "410", "456", "457", "499" -> WeatherCode.SNOW
            "404", "405", "406" -> WeatherCode.SLEET
            "500", "501", "509", "510", "514", "515" -> WeatherCode.FOG
            "502", "511", "512", "513" -> WeatherCode.HAZE
            "503", "504", "507", "508" -> WeatherCode.WIND
            else -> null
        }
    }

    private fun average(vararg values: Double?): Double? {
        val validValues = values.filterNotNull()
        return if (validValues.isEmpty()) null else validValues.average()
    }

    private fun getLanguageCode(locale: Locale): String {
        return when {
            locale.language == "zh" &&
                (locale.script == "Hant" || locale.country in arrayOf("TW", "HK", "MO")) -> "zh-hant"
            else -> locale.language
        }
    }

    private fun String?.toDate(location: Location): Date? {
        if (this.isNullOrEmpty()) return null
        for (pattern in DATE_PATTERNS) {
            try {
                return SimpleDateFormat(pattern, Locale.US).apply {
                    timeZone = location.timeZone
                    isLenient = false
                }.parse(this)
            } catch (e: Exception) {
                // Try the next pattern
            }
        }
        return null
    }

    private fun QWeatherUnitValue?.toTemperature(): Temperature? {
        val value = this?.value ?: return null
        return when (this.unit?.lowercase()) {
            "°f", "f" -> value.fahrenheit
            else -> value.celsius
        }
    }

    private fun QWeatherUnitValue?.toSpeed(): Speed? {
        val value = this?.value ?: return null
        return when (this.unit?.lowercase()) {
            "km/h", "kmh" -> value.kilometersPerHour
            "mph" -> value.milesPerHour
            else -> value.metersPerSecond
        }
    }

    private fun QWeatherUnitValue?.toDistance(): Distance? {
        val value = this?.value ?: return null
        return when (this.unit?.lowercase()) {
            "km" -> value.kilometers
            "mi", "mile", "miles" -> value.miles
            else -> value.meters
        }
    }

    private fun QWeatherUnitValue?.toPollutantConcentration(code: String?): PollutantConcentration? {
        val value = this?.value ?: return null
        return when (unit?.lowercase()) {
            "mg/m3", "mg/m³" -> value.milligramsPerCubicMeter
            "ppb" -> (value * getMolecularWeight(code) / MOLAR_VOLUME_STANDARD).microgramsPerCubicMeter
            "ppm" -> (value * getMolecularWeight(code) * 1000 / MOLAR_VOLUME_STANDARD).microgramsPerCubicMeter
            else -> value.microgramsPerCubicMeter
        }
    }

    private fun getMolecularWeight(code: String?): Double {
        return when (code) {
            "co" -> 28.01
            "no2" -> 46.0055
            "o3" -> 48.0
            "so2" -> 64.066
            else -> 1.0
        }
    }

    private fun QWeatherUnitValue?.toPressure(): Pressure? {
        val value = this?.value ?: return null
        return when (this.unit?.lowercase()) {
            "pa" -> value.pascals
            else -> value.hectopascals
        }
    }

    private fun QWeatherUnitValue?.toPrecipitation(): PrecipitationUnit? {
        val value = this?.value ?: return null
        return when (this.unit?.lowercase()) {
            "cm" -> value.centimeters
            "in", "inch", "inches" -> value.inches
            else -> value.millimeters
        }
    }

    // CONFIG
    private val config = SourceConfigStore(context, id)
    private var instance: String
        set(value) {
            config.edit().putString("instance", normalizeHost(value)).apply()
        }
        get() = config.getString("instance", null) ?: ""

    private val baseUrl: String
        get() = if (instance.isEmpty()) "" else "https://$instance/"

    private fun normalizeHost(value: String): String {
        return value.trim()
            .replace(SCHEME_REGEX, "")
            .trimEnd('/')
    }

    private var apikey: String
        set(value) {
            config.edit().putString("apikey", value).apply()
        }
        get() = config.getString("apikey", null) ?: ""

    override val isConfigured
        get() = apikey.isNotEmpty() && instance.isNotEmpty()
    override val isRestricted = false

    override fun getPreferences(context: Context): List<Preference> {
        return listOf(
            EditTextPreference(
                titleId = R.string.settings_weather_source_qweather_api_host,
                summary = { c, content ->
                    content.ifEmpty {
                        c.getString(R.string.settings_weather_source_qweather_api_host_summary)
                    }
                },
                content = instance,
                placeholder = "",
                regex = HOST_REGEX,
                regexError = context.getString(R.string.settings_weather_source_qweather_api_host_invalid),
                keyboardType = KeyboardType.Uri,
                onValueChanged = {
                    instance = it
                }
            ),
            EditTextPreference(
                titleId = R.string.settings_weather_source_qweather_api_key,
                summary = { c, content ->
                    content.ifEmpty {
                        c.getString(R.string.settings_source_default_value)
                    }
                },
                content = apikey,
                onValueChanged = {
                    apikey = it
                }
            )
        )
    }

    companion object {
        // Core weather data is included in the free pay-as-you-go tier (50,000 requests/month)
        private const val QWEATHER_DAILY_DAYS = 10
        private const val QWEATHER_HOURLY_HOURS = 24
        private const val QWEATHER_LOCATION_SEARCH_RESULTS = 10
        private const val MOLAR_VOLUME_STANDARD = 24.45
        private val SCHEME_REGEX = Regex("^https?://", RegexOption.IGNORE_CASE)
        private val HOST_REGEX = Regex("^$|^(https?://)?[-a-zA-Z0-9]+(\\.[-a-zA-Z0-9]+)+(:\\d{1,5})?/?$")

        private val DATE_PATTERNS = arrayOf(
            "yyyy-MM-dd'T'HH:mm:ss.SSSXXX",
            "yyyy-MM-dd'T'HH:mm:ssXXX",
            "yyyy-MM-dd'T'HH:mmXXX",
            "yyyy-MM-dd'T'HH:mm:ss.SSS",
            "yyyy-MM-dd'T'HH:mm:ss",
            "yyyy-MM-dd'T'HH:mm"
        )
    }
}
