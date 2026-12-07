package com.example.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AlarmAdd
import androidx.compose.material.icons.rounded.DirectionsBus
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.DirectionsSubway
import androidx.compose.material.icons.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Tram
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.CommuteHelper
import com.example.data.CommutePlan
import com.example.data.CommuteSettings
import com.example.data.NearbyStop
import com.example.data.ScheduleTimeUtils
import com.example.data.TransportMode

@Composable
fun CommuteScreen(
    settings: CommuteSettings,
    plan: CommutePlan?,
    autoFirstLesson: Pair<String, String>,
    isCalculating: Boolean,
    errorMessage: String?,
    onUseGpsLocation: () -> Unit,
    onCalculateRoute: (homeQuery: String, schoolName: String, schoolAddressQuery: String) -> Unit,
    onSelectTransport: (TransportMode) -> Unit,
    onSelectPrepMinutes: (Int) -> Unit,
    onLessonTimeOverrideChange: (String) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    var homeInput by remember { mutableStateOf(settings.homeLabel) }
    var schoolNameInput by remember { mutableStateOf(settings.schoolName) }
    var schoolAddressInput by remember { mutableStateOf(settings.schoolAddress) }
    var lessonOverrideInput by remember { mutableStateOf(settings.overrideLessonTime) }
    var permissionDeniedNote by remember { mutableStateOf(false) }

    LaunchedEffect(settings.homeLabel) {
        if (settings.homeLabel.isNotBlank()) {
            homeInput = settings.homeLabel
        }
    }
    LaunchedEffect(settings.schoolAddress) {
        if (settings.schoolAddress.isNotBlank() && schoolAddressInput.isBlank()) {
            schoolAddressInput = settings.schoolAddress
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            permissionDeniedNote = false
            onUseGpsLocation()
        } else {
            permissionDeniedNote = true
        }
    }

    fun requestGpsHome() {
        val fineGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarseGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (fineGranted || coarseGranted) {
            permissionDeniedNote = false
            onUseGpsLocation()
        } else {
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                CommuteHeroCard(
                    settings = settings,
                    plan = plan,
                    autoFirstLesson = autoFirstLesson,
                    isCalculating = isCalculating,
                    onSetAlarm = { hour, minute, leaveTime ->
                        val ok = CommuteHelper.setSystemAlarm(
                            context = context,
                            hour = hour,
                            minute = minute,
                            schoolName = settings.schoolName,
                            leaveTime = leaveTime
                        )
                        if (!ok) {
                            onShowMessage("Не найдено приложение будильника на устройстве")
                        }
                    },
                    onOpenGoogleMaps = {
                        val ok = CommuteHelper.openGoogleMapsDirections(context, settings)
                        if (!ok) {
                            onShowMessage("Укажите адрес школы и откройте Google Карты")
                        }
                    }
                )
            }

            item {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                    ),
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Откуда и в какую школу",
                            style = MaterialTheme.typography.titleMedium
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = homeInput,
                                onValueChange = { homeInput = it.take(140) },
                                label = { Text("Откуда (дом)") },
                                placeholder = { Text("Город, улица или нажмите GPS") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("commute_home_input")
                            )
                            FilledTonalButton(
                                onClick = ::requestGpsHome,
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 16.dp),
                                modifier = Modifier.testTag("gps_home_btn")
                            ) {
                                Icon(Icons.Rounded.MyLocation, contentDescription = "Определить по GPS", modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("GPS")
                            }
                        }

                        if (permissionDeniedNote) {
                            Text(
                                text = "Доступ к GPS не выдан — вы можете ввести улицу и город вручную.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                        }

                        OutlinedTextField(
                            value = schoolNameInput,
                            onValueChange = { schoolNameInput = it.take(100) },
                            label = { Text("Школа") },
                            placeholder = { Text("Например: Школа № 1543") },
                            leadingIcon = { Icon(Icons.Rounded.School, contentDescription = null) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("commute_school_name_input")
                        )

                        OutlinedTextField(
                            value = schoolAddressInput,
                            onValueChange = { schoolAddressInput = it.take(160) },
                            label = { Text("Адрес школы или город (для точной карты)") },
                            placeholder = { Text("Например: Москва, ул. Мира 10") },
                            leadingIcon = { Icon(Icons.Rounded.Place, contentDescription = null) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("commute_school_addr_input")
                        )

                        if (errorMessage != null) {
                            Surface(
                                color = MaterialTheme.colorScheme.errorContainer,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = errorMessage,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }

                        Button(
                            onClick = {
                                onCalculateRoute(homeInput, schoolNameInput, schoolAddressInput)
                            },
                            enabled = !isCalculating,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("calculate_commute_btn")
                        ) {
                            if (isCalculating) {
                                CircularProgressIndicator(
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Ищем маршрут и остановки…")
                            } else {
                                Text("Рассчитать дорогу и будильник")
                            }
                        }
                    }
                }
            }

            item {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                    ),
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "На чём едете и во сколько уроки",
                            style = MaterialTheme.typography.titleMedium
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            TransportMode.entries.forEach { mode ->
                                val icon = when (mode) {
                                    TransportMode.TRAM -> Icons.Rounded.Tram
                                    TransportMode.MARSHRUTKA -> Icons.Rounded.DirectionsBus
                                    TransportMode.METRO -> Icons.Rounded.DirectionsSubway
                                    TransportMode.WALK -> Icons.Rounded.DirectionsWalk
                                    TransportMode.CAR -> Icons.Rounded.DirectionsCar
                                }
                                FilterChip(
                                    selected = settings.transportMode == mode,
                                    onClick = { onSelectTransport(mode) },
                                    leadingIcon = { Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                    label = { Text(mode.shortRu) },
                                    modifier = Modifier.testTag("transport_${mode.name.lowercase()}")
                                )
                            }
                        }

                        Text(
                            text = "Начало уроков (авто: ${autoFirstLesson.first} — ${autoFirstLesson.second})",
                            style = MaterialTheme.typography.labelLarge
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = settings.overrideLessonTime.isBlank(),
                                onClick = {
                                    lessonOverrideInput = ""
                                    onLessonTimeOverrideChange("")
                                },
                                label = { Text("Авто (${autoFirstLesson.first})") }
                            )
                            listOf("08:00", "08:30", "09:00", "09:30").forEach { slot ->
                                FilterChip(
                                    selected = settings.overrideLessonTime == slot,
                                    onClick = {
                                        lessonOverrideInput = slot
                                        onLessonTimeOverrideChange(slot)
                                    },
                                    label = { Text(slot) }
                                )
                            }
                        }

                        OutlinedTextField(
                            value = lessonOverrideInput,
                            onValueChange = { raw ->
                                lessonOverrideInput = raw.take(5)
                                val normalized = ScheduleTimeUtils.normalizeTime(raw)
                                if (raw.isBlank() || normalized != null) {
                                    onLessonTimeOverrideChange(normalized ?: "")
                                }
                            },
                            label = { Text("Или своё время первого урока (ЧЧ:ММ)") },
                            placeholder = { Text(autoFirstLesson.first) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("commute_lesson_time_input")
                        )

                        Text(
                            text = "Сколько минут нужно на сборы дома",
                            style = MaterialTheme.typography.labelLarge
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(20, 30, 35, 45, 60).forEach { mins ->
                                FilterChip(
                                    selected = settings.prepMinutes == mins,
                                    onClick = { onSelectPrepMinutes(mins) },
                                    label = { Text("$mins мин") }
                                )
                            }
                        }
                    }
                }
            }

            item {
                StopsAndMapsCard(
                    settings = settings,
                    plan = plan,
                    onOpenStopInMaps = { stop ->
                        CommuteHelper.openGoogleMapsNearbyStops(
                            context = context,
                            lat = stop.lat,
                            lng = stop.lng,
                            queryText = stop.name
                        )
                    },
                    onSearchTramStops = {
                        CommuteHelper.openGoogleMapsNearbyStops(
                            context = context,
                            lat = settings.homeLat,
                            lng = settings.homeLng,
                            queryText = "остановка трамвая"
                        )
                    },
                    onSearchMarshrutkaStops = {
                        CommuteHelper.openGoogleMapsNearbyStops(
                            context = context,
                            lat = settings.homeLat,
                            lng = settings.homeLng,
                            queryText = "остановка маршрутка автобус"
                        )
                    }
                )
            }

            item { Spacer(modifier = Modifier.height(14.dp)) }
        }
    }
}

@Composable
private fun CommuteHeroCard(
    settings: CommuteSettings,
    plan: CommutePlan?,
    autoFirstLesson: Pair<String, String>,
    isCalculating: Boolean,
    onSetAlarm: (hour: Int, minute: Int, leaveTime: String) -> Unit,
    onOpenGoogleMaps: () -> Unit
) {
    val chalkboardBrush = Brush.linearGradient(
        colors = listOf(Color(0xFF1E3A34), Color(0xFF132622))
    )
    Card(
        shape = RoundedCornerShape(26.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(chalkboardBrush)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "ДОРОГА В ШКОЛУ",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color(0xFFA7D3C5)
                )
                Surface(
                    color = Color(0xFFD97706),
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text(
                        text = plan?.let { "${it.lessonStartTime} • ${it.lessonDayHint}" }
                            ?: "Уроки в ${autoFirstLesson.first}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            if (plan != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        color = Color(0xFF274941),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = "Взвести будильник",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFA7D3C5)
                            )
                            Text(
                                text = plan.wakeUpTime,
                                style = MaterialTheme.typography.headlineMedium,
                                color = Color(0xFFFDE68A)
                            )
                            Text(
                                text = "сборы ${settings.prepMinutes} мин",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFCDE8DF)
                            )
                        }
                    }
                    Surface(
                        color = Color(0xFF274941),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = "Выйти из дома",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFA7D3C5)
                            )
                            Text(
                                text = plan.leaveHomeTime,
                                style = MaterialTheme.typography.headlineMedium,
                                color = Color.White
                            )
                            Text(
                                text = "~${plan.totalCommuteMin} мин • ${plan.distanceKm} км",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFCDE8DF)
                            )
                        }
                    }
                }

                val breakdown = if (plan.walkToStopMin > 0) {
                    "Пешком до остановки ${plan.walkToStopMin} мин • ${settings.transportMode.shortRu} ~${plan.rideMin} мин • до школы ${plan.walkToSchoolMin} мин (+${plan.bufferMin} мин запас)"
                } else {
                    "Пешком ~${plan.rideMin} мин (+${plan.bufferMin} мин запас) • ${plan.routeSourceNote}"
                }
                Text(
                    text = breakdown,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFCDE8DF)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            onSetAlarm(plan.wakeHour, plan.wakeMinute, plan.leaveHomeTime)
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFD97706),
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("set_school_alarm_btn")
                    ) {
                        Icon(Icons.Rounded.AlarmAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Будильник ${plan.wakeUpTime}", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    FilledTonalButton(
                        onClick = onOpenGoogleMaps,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("open_google_maps_btn")
                    ) {
                        Icon(Icons.Rounded.Map, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Google Карты", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            } else {
                Text(
                    text = if (isCalculating) "Рассчитываем маршрут…" else "Настройте маршрут до школы",
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White
                )
                Text(
                    text = "Нажмите «GPS» рядом с полем дома и укажите школу ниже — приложение посчитает дорогу на трамвае, маршрутке или пешком и подскажет время будильника.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFCDE8DF)
                )
            }
        }
    }
}

@Composable
private fun StopsAndMapsCard(
    settings: CommuteSettings,
    plan: CommutePlan?,
    onOpenStopInMaps: (NearbyStop) -> Unit,
    onSearchTramStops: () -> Unit,
    onSearchMarshrutkaStops: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
        ),
        shape = RoundedCornerShape(22.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Где трамвай, маршрутка и остановки",
                style = MaterialTheme.typography.titleMedium
            )

            if (plan != null && (plan.nearbyHomeStops.isNotEmpty() || plan.nearbySchoolStops.isNotEmpty())) {
                if (plan.nearbyHomeStops.isNotEmpty()) {
                    Text(
                        text = "Рядом с домом",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    plan.nearbyHomeStops.forEach { stop ->
                        StopRowItem(stop = stop, onClick = { onOpenStopInMaps(stop) })
                    }
                }
                if (plan.nearbySchoolStops.isNotEmpty()) {
                    Text(
                        text = "Рядом со школой",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    plan.nearbySchoolStops.forEach { stop ->
                        StopRowItem(stop = stop, onClick = { onOpenStopInMaps(stop) })
                    }
                }
            } else {
                Text(
                    text = if (settings.homeLat == null) {
                        "Определите местоположение по GPS или рассчитайте маршрут, чтобы увидеть ближайшие остановки и маршруты."
                    } else {
                        "Откройте ближайшие остановки прямо в Google Картах, чтобы увидеть расписание трамваев и маршруток."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onSearchTramStops,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("find_tram_stops_btn")
                ) {
                    Icon(Icons.Rounded.Tram, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Трамваи рядом", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = onSearchMarshrutkaStops,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("find_marshrutka_stops_btn")
                ) {
                    Icon(Icons.Rounded.DirectionsBus, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Маршрутки рядом", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
private fun StopRowItem(
    stop: NearbyStop,
    onClick: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = if (stop.kind == "Трамвай") Icons.Rounded.Tram else Icons.Rounded.DirectionsBus,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stop.name,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${stop.kind} • ~${stop.distanceMeters} м",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = "Карта →",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}
