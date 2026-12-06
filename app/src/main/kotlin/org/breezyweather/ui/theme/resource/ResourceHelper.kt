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

package org.breezyweather.ui.theme.resource

import android.animation.Animator
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.drawable.Drawable
import android.graphics.drawable.Icon
import android.net.Uri
import androidx.annotation.DrawableRes
import androidx.annotation.Size
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.createBitmap
import breezyweather.domain.weather.reference.WeatherCode
import org.breezyweather.R
import org.breezyweather.common.extensions.formatMeasure
import org.breezyweather.common.options.NotificationTextColor
import org.breezyweather.ui.theme.resource.providers.DefaultResourceProvider
import org.breezyweather.ui.theme.resource.providers.ResourceProvider
import org.breezyweather.unit.formatting.UnitWidth
import org.breezyweather.unit.temperature.Temperature
import org.breezyweather.unit.temperature.TemperatureUnit

object ResourceHelper {
    fun getWeatherIcon(
        provider: ResourceProvider,
        code: WeatherCode,
        dayTime: Boolean,
    ): Drawable {
        return provider.getWeatherIcon(code, dayTime)
    }

    /**
     * Returns the weather icon, using tiered rain and snow icons for sources that provide
     * an intensity-distinguishable weather description (China and QWeather).
     * Other sources keep the icon provided by the selected icon pack.
     */
    fun getWeatherIcon(
        context: Context,
        provider: ResourceProvider,
        code: WeatherCode,
        dayTime: Boolean,
        forecastSource: String?,
        weatherText: String?,
    ): Drawable {
        if (isTieredWeatherSource(forecastSource)) {
            getTieredWeatherIconKind(weatherText)?.let { kind ->
                getTieredWeatherIconId(kind, dayTime).let { drawableRes ->
                    ResourcesCompat.getDrawable(context.resources, drawableRes, context.theme)?.let { return it }
                }
            }
        }
        return provider.getWeatherIcon(code, dayTime)
    }

    private fun isTieredWeatherSource(forecastSource: String?): Boolean {
        return forecastSource == "china" || forecastSource == "qweather"
    }

    private enum class TieredWeatherIcon {
        RAIN_LIGHT,
        RAIN_MODERATE,
        RAIN_HEAVY,
        RAIN_STORM,
        RAIN_SHOWERS,
        SNOW_LIGHT,
        SNOW_MODERATE,
        SNOW_HEAVY,
        SNOW_STORM,
        SNOW_SHOWERS,
    }

    private fun getTieredWeatherIconKind(weatherText: String?): TieredWeatherIcon? {
        val text = weatherText?.lowercase()?.trim() ?: return null
        return when (text) {
            "light rain", "light to moderate rain", "drizzle",
            "小雨", "小到中雨", "毛毛雨", "细雨",
            -> TieredWeatherIcon.RAIN_LIGHT
            "moderate rain", "moderate to heavy rain",
            "中雨", "中到大雨",
            -> TieredWeatherIcon.RAIN_MODERATE
            "heavy rain", "extreme rain",
            "大雨", "极端降雨",
            -> TieredWeatherIcon.RAIN_HEAVY
            "rainstorm", "heavy rainstorm", "severe rainstorm",
            "heavy rain to rainstorm", "rainstorm to heavy rainstorm",
            "heavy rainstorm to severe rainstorm",
            "暴雨", "大暴雨", "特大暴雨", "大到暴雨", "暴雨到大暴雨", "大暴雨到特大暴雨",
            -> TieredWeatherIcon.RAIN_STORM
            "rain showers", "shower rain", "heavy shower rain",
            "阵雨", "强阵雨", "陣雨", "強陣雨",
            -> TieredWeatherIcon.RAIN_SHOWERS
            "light snow", "light to moderate snow",
            "小雪", "小到中雪",
            -> TieredWeatherIcon.SNOW_LIGHT
            "moderate snow", "moderate to heavy snow",
            "中雪", "中到大雪",
            -> TieredWeatherIcon.SNOW_MODERATE
            "heavy snow", "大雪",
            -> TieredWeatherIcon.SNOW_HEAVY
            "snowstorm", "heavy snow to snowstorm", "暴雪", "大到暴雪",
            -> TieredWeatherIcon.SNOW_STORM
            "snow showers", "阵雪", "陣雪",
            -> TieredWeatherIcon.SNOW_SHOWERS
            else -> null
        }
    }

    @DrawableRes
    private fun getTieredWeatherIconId(kind: TieredWeatherIcon, dayTime: Boolean): Int {
        return when (kind) {
            TieredWeatherIcon.RAIN_LIGHT -> R.drawable.weather_rain_light
            TieredWeatherIcon.RAIN_MODERATE -> R.drawable.weather_rain_moderate
            TieredWeatherIcon.RAIN_HEAVY -> R.drawable.weather_rain_heavy
            TieredWeatherIcon.RAIN_STORM -> R.drawable.weather_rain_storm
            TieredWeatherIcon.RAIN_SHOWERS -> if (dayTime) {
                R.drawable.weather_rain_showers
            } else {
                R.drawable.weather_rain_light
            }
            TieredWeatherIcon.SNOW_LIGHT -> R.drawable.weather_snow_light
            TieredWeatherIcon.SNOW_MODERATE -> R.drawable.weather_snow_moderate
            TieredWeatherIcon.SNOW_HEAVY -> R.drawable.weather_snow_heavy
            TieredWeatherIcon.SNOW_STORM -> R.drawable.weather_snow_storm
            TieredWeatherIcon.SNOW_SHOWERS -> if (dayTime) {
                R.drawable.weather_snow_showers
            } else {
                R.drawable.weather_snow_light
            }
        }
    }

    @DrawableRes
    private fun getTieredMinimalXmlIconId(kind: TieredWeatherIcon): Int {
        return when (kind) {
            TieredWeatherIcon.RAIN_LIGHT -> R.drawable.weather_rain_light_mini_xml
            TieredWeatherIcon.RAIN_MODERATE -> R.drawable.weather_rain_moderate_mini_xml
            TieredWeatherIcon.RAIN_HEAVY -> R.drawable.weather_rain_heavy_mini_xml
            TieredWeatherIcon.RAIN_STORM -> R.drawable.weather_rain_storm_mini_xml
            TieredWeatherIcon.RAIN_SHOWERS -> R.drawable.weather_rain_showers_mini_xml
            TieredWeatherIcon.SNOW_LIGHT -> R.drawable.weather_snow_light_mini_xml
            TieredWeatherIcon.SNOW_MODERATE -> R.drawable.weather_snow_moderate_mini_xml
            TieredWeatherIcon.SNOW_HEAVY -> R.drawable.weather_snow_heavy_mini_xml
            TieredWeatherIcon.SNOW_STORM -> R.drawable.weather_snow_storm_mini_xml
            TieredWeatherIcon.SNOW_SHOWERS -> R.drawable.weather_snow_showers_mini_xml
        }
    }

    @DrawableRes
    private fun getTieredMinimalIconId(kind: TieredWeatherIcon, textColor: String?): Int {
        fun pick(light: Int, grey: Int, dark: Int): Int {
            return when (textColor) {
                "light" -> light
                "dark" -> dark
                else -> grey
            }
        }
        return when (kind) {
            TieredWeatherIcon.RAIN_LIGHT -> pick(
                R.drawable.weather_rain_light_mini_light,
                R.drawable.weather_rain_light_mini_grey,
                R.drawable.weather_rain_light_mini_dark
            )
            TieredWeatherIcon.RAIN_MODERATE -> pick(
                R.drawable.weather_rain_moderate_mini_light,
                R.drawable.weather_rain_moderate_mini_grey,
                R.drawable.weather_rain_moderate_mini_dark
            )
            TieredWeatherIcon.RAIN_HEAVY -> pick(
                R.drawable.weather_rain_heavy_mini_light,
                R.drawable.weather_rain_heavy_mini_grey,
                R.drawable.weather_rain_heavy_mini_dark
            )
            TieredWeatherIcon.RAIN_STORM -> pick(
                R.drawable.weather_rain_storm_mini_light,
                R.drawable.weather_rain_storm_mini_grey,
                R.drawable.weather_rain_storm_mini_dark
            )
            TieredWeatherIcon.RAIN_SHOWERS -> pick(
                R.drawable.weather_rain_showers_mini_light,
                R.drawable.weather_rain_showers_mini_grey,
                R.drawable.weather_rain_showers_mini_dark
            )
            TieredWeatherIcon.SNOW_LIGHT -> pick(
                R.drawable.weather_snow_light_mini_light,
                R.drawable.weather_snow_light_mini_grey,
                R.drawable.weather_snow_light_mini_dark
            )
            TieredWeatherIcon.SNOW_MODERATE -> pick(
                R.drawable.weather_snow_moderate_mini_light,
                R.drawable.weather_snow_moderate_mini_grey,
                R.drawable.weather_snow_moderate_mini_dark
            )
            TieredWeatherIcon.SNOW_HEAVY -> pick(
                R.drawable.weather_snow_heavy_mini_light,
                R.drawable.weather_snow_heavy_mini_grey,
                R.drawable.weather_snow_heavy_mini_dark
            )
            TieredWeatherIcon.SNOW_STORM -> pick(
                R.drawable.weather_snow_storm_mini_light,
                R.drawable.weather_snow_storm_mini_grey,
                R.drawable.weather_snow_storm_mini_dark
            )
            TieredWeatherIcon.SNOW_SHOWERS -> pick(
                R.drawable.weather_snow_showers_mini_light,
                R.drawable.weather_snow_showers_mini_grey,
                R.drawable.weather_snow_showers_mini_dark
            )
        }
    }

    @Size(3)
    fun getWeatherIcons(
        provider: ResourceProvider,
        code: WeatherCode,
        dayTime: Boolean,
    ): Array<Drawable?> {
        return provider.getWeatherIcons(code, dayTime)
    }

    @Size(3)
    fun getWeatherAnimators(
        provider: ResourceProvider,
        code: WeatherCode,
        dayTime: Boolean,
    ): Array<Animator?> {
        return provider.getWeatherAnimators(code, dayTime)
    }

    fun getWidgetNotificationIcon(
        provider: ResourceProvider,
        code: WeatherCode,
        dayTime: Boolean,
        minimal: Boolean,
        textColor: String?,
    ): Drawable {
        if (minimal) {
            return when (textColor) {
                "light" -> provider.getMinimalLightIcon(code, dayTime)
                "dark" -> provider.getMinimalDarkIcon(code, dayTime)
                else -> provider.getMinimalGreyIcon(code, dayTime)
            }
        }
        return provider.getWeatherIcon(code, dayTime)
    }

    fun getWidgetNotificationIcon(
        provider: ResourceProvider,
        code: WeatherCode,
        dayTime: Boolean,
        minimal: Boolean,
        darkText: Boolean,
    ): Drawable {
        return getWidgetNotificationIcon(provider, code, dayTime, minimal, if (darkText) "dark" else "light")
    }

    fun getWidgetNotificationIcon(
        context: Context,
        provider: ResourceProvider,
        code: WeatherCode,
        dayTime: Boolean,
        minimal: Boolean,
        textColor: String?,
        forecastSource: String?,
        weatherText: String?,
    ): Drawable {
        if (isTieredWeatherSource(forecastSource)) {
            getTieredWeatherIconKind(weatherText)?.let { kind ->
                val drawableRes = if (minimal) {
                    getTieredMinimalIconId(kind, textColor)
                } else {
                    getTieredWeatherIconId(kind, dayTime)
                }
                ResourcesCompat.getDrawable(context.resources, drawableRes, context.theme)?.let { return it }
            }
        }
        return getWidgetNotificationIcon(provider, code, dayTime, minimal, textColor)
    }

    fun getWidgetNotificationIcon(
        context: Context,
        provider: ResourceProvider,
        code: WeatherCode,
        dayTime: Boolean,
        minimal: Boolean,
        darkText: Boolean,
        forecastSource: String?,
        weatherText: String?,
    ): Drawable {
        return getWidgetNotificationIcon(
            context,
            provider,
            code,
            dayTime,
            minimal,
            if (darkText) "dark" else "light",
            forecastSource,
            weatherText
        )
    }

    fun getWidgetNotificationIconUri(
        provider: ResourceProvider,
        code: WeatherCode,
        dayTime: Boolean,
        minimal: Boolean,
        textColor: NotificationTextColor?,
    ): Uri {
        if (minimal) {
            return when (textColor) {
                NotificationTextColor.LIGHT -> provider.getMinimalLightIconUri(code, dayTime)
                NotificationTextColor.DARK -> provider.getMinimalDarkIconUri(code, dayTime)
                else -> provider.getMinimalGreyIconUri(code, dayTime)
            }
        }
        return provider.getWeatherIconUri(code, dayTime)
    }

    fun getWidgetNotificationIconUri(
        context: Context,
        provider: ResourceProvider,
        code: WeatherCode,
        dayTime: Boolean,
        minimal: Boolean,
        textColor: NotificationTextColor?,
        forecastSource: String?,
        weatherText: String?,
    ): Uri {
        if (isTieredWeatherSource(forecastSource)) {
            getTieredWeatherIconKind(weatherText)?.let { kind ->
                val drawableRes = if (minimal) {
                    getTieredMinimalIconId(
                        kind,
                        when (textColor) {
                            NotificationTextColor.LIGHT -> "light"
                            NotificationTextColor.DARK -> "dark"
                            else -> null
                        }
                    )
                } else {
                    getTieredWeatherIconId(kind, dayTime)
                }
                return Uri.Builder()
                    .scheme("android.resource")
                    .authority(context.packageName)
                    .appendPath("drawable")
                    .appendPath(context.resources.getResourceEntryName(drawableRes))
                    .build()
            }
        }
        return getWidgetNotificationIconUri(provider, code, dayTime, minimal, textColor)
    }

    fun getMinimalXmlIcon(
        provider: ResourceProvider,
        code: WeatherCode,
        daytime: Boolean,
    ): Drawable {
        return provider.getMinimalXmlIcon(code, daytime)
    }

    fun getMinimalIcon(
        provider: ResourceProvider,
        code: WeatherCode,
        daytime: Boolean,
    ): Icon {
        return provider.getMinimalIcon(code, daytime)
    }

    fun getMinimalIcon(
        context: Context,
        provider: ResourceProvider,
        code: WeatherCode,
        daytime: Boolean,
        forecastSource: String?,
        weatherText: String?,
    ): Icon {
        if (isTieredWeatherSource(forecastSource)) {
            getTieredWeatherIconKind(weatherText)?.let { kind ->
                return Icon.createWithResource(context, getTieredMinimalXmlIconId(kind))
            }
        }
        return provider.getMinimalIcon(code, daytime)
    }

    @DrawableRes
    fun getDefaultMinimalXmlIconId(
        code: WeatherCode?,
        daytime: Boolean,
    ): Int {
        if (code == null) {
            return R.drawable.weather_clear_day_mini_xml
        }
        val id = DefaultResourceProvider().getMinimalXmlIconId(code, daytime)
        return if (id == 0) R.drawable.weather_clear_day_mini_xml else id
    }

    @DrawableRes
    fun getDefaultMinimalXmlIconId(
        code: WeatherCode?,
        daytime: Boolean,
        forecastSource: String?,
        weatherText: String?,
    ): Int {
        if (isTieredWeatherSource(forecastSource)) {
            getTieredWeatherIconKind(weatherText)?.let { kind ->
                return getTieredMinimalXmlIconId(kind)
            }
        }
        return getDefaultMinimalXmlIconId(code, daytime)
    }

    fun getShortcutsIcon(
        provider: ResourceProvider,
        code: WeatherCode,
        dayTime: Boolean,
    ): Drawable {
        return provider.getShortcutsIcon(code, dayTime)
    }

    fun getShortcutsForegroundIcon(
        provider: ResourceProvider,
        code: WeatherCode,
        dayTime: Boolean,
    ): Drawable {
        return provider.getShortcutsForegroundIcon(code, dayTime)
    }

    fun getSunDrawable(provider: ResourceProvider): Drawable {
        return provider.sunDrawable
    }

    fun getMoonDrawable(provider: ResourceProvider): Drawable {
        return provider.moonDrawable
    }

    fun createTempBitmap(context: Context, temp: Temperature, temperatureUnit: TemperatureUnit): Bitmap {
        val temperatureFormatted = temp.formatMeasure(
            context,
            temperatureUnit,
            valueWidth = UnitWidth.NARROW,
            unitWidth = UnitWidth.NARROW
        )

        val iconSize = 72
        val bounds = Rect()
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = iconSize.toFloat()
            typeface = ResourcesCompat.getFont(context, R.font.asap_condensed_bold)
            getTextBounds(temperatureFormatted, 0, temperatureFormatted.length, bounds)
        }

        // Consider leading whitespace and descenders to properly center the text.
        // Thanks to https://stackoverflow.com/a/32081250.
        val bitmap = createBitmap(bounds.right, iconSize)
        val canvas = Canvas(bitmap)
        canvas.drawText(
            temperatureFormatted,
            (bitmap.getWidth() - bounds.width()) / 2f - bounds.left,
            (bitmap.getHeight() + bounds.height()) / 2f - bounds.bottom,
            paint
        )

        return bitmap
    }
}
