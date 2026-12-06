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

package org.breezyweather.sources.qweather.json

import kotlinx.serialization.Serializable

@Serializable
data class QWeatherDaily(
    val forecastStartTime: String? = null,
    val forecastEndTime: String? = null,
    val temperatureMax: QWeatherUnitValue? = null,
    val temperatureMin: QWeatherUnitValue? = null,
    val temperatureAvg: QWeatherUnitValue? = null,
    val uvIndexMax: Double? = null,
    val daytime: QWeatherForecastPeriod? = null,
    val nighttime: QWeatherForecastPeriod? = null,
)

@Serializable
data class QWeatherForecastPeriod(
    val forecastStartTime: String? = null,
    val forecastEndTime: String? = null,
    val condition: QWeatherCondition? = null,
    val temperatureMax: QWeatherUnitValue? = null,
    val temperatureMin: QWeatherUnitValue? = null,
    val wind: QWeatherWind? = null,
    val windGustMax: QWeatherUnitValue? = null,
    val precipitation: QWeatherPrecipitation? = null,
    val cloudCover: Double? = null,
    val humidity: Double? = null,
)
