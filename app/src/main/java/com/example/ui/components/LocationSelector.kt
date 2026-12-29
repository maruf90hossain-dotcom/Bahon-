package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.data.AppLanguage
import com.example.data.BangladeshGeography
import com.example.data.LocationLevel
import com.example.data.LocationNode

data class SelectedLocation(
    val division: String,
    val district: String,
    val upazila: String,
    val union: String,
    val area: String,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BangladeshLocationCascade(
    labelPrefix: String,
    language: AppLanguage,
    dynamicLocations: List<LocationNode>,
    value: SelectedLocation,
    onChange: (SelectedLocation) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isBn = language == AppLanguage.BN

    // Merge static 8 divisions with any admin-added dynamic divisions
    val divisionOptions = remember(dynamicLocations) {
        val base = BangladeshGeography.divisions.map { it.nameEn to it.nameBn }
        val extra = dynamicLocations
            .filter { it.levelEnum == LocationLevel.DIVISION && it.active }
            .map { it.nameEn to it.nameBn }
        (base + extra).distinctBy { it.first.lowercase() }
    }

    // Merge static 64 districts for selected division with dynamic districts
    val districtOptions = remember(value.division, dynamicLocations) {
        val staticDiv = BangladeshGeography.divisions.firstOrNull {
            it.nameEn.equals(value.division, ignoreCase = true)
        }
        val base = staticDiv?.districts?.map { it.nameEn to it.nameBn }.orEmpty()
        val extra = dynamicLocations
            .filter {
                it.levelEnum == LocationLevel.DISTRICT &&
                    it.active &&
                    it.divisionName.equals(value.division, ignoreCase = true)
            }
            .map { it.nameEn to it.nameBn }
        (base + extra).distinctBy { it.first.lowercase() }
    }

    // Merge sample upazilas + dynamic upazilas for selected district
    val upazilaOptions = remember(value.district, dynamicLocations) {
        val staticDist = BangladeshGeography.findDistrict(value.district)
        val base = staticDist?.sampleUpazilas?.map { it.nameEn to it.nameBn }.orEmpty()
        val extra = dynamicLocations
            .filter {
                it.levelEnum == LocationLevel.UPAZILA &&
                    it.active &&
                    it.districtName.equals(value.district, ignoreCase = true)
            }
            .map { it.nameEn to it.nameBn }
        (base + extra).distinctBy { it.first.lowercase() }
    }

    // Dynamic unions & areas for selected district
    val unionOptions = remember(value.district, dynamicLocations) {
        dynamicLocations
            .filter {
                it.levelEnum == LocationLevel.UNION &&
                    it.active &&
                    it.districtName.equals(value.district, ignoreCase = true)
            }
            .map { it.nameEn to it.nameBn }
            .distinctBy { it.first.lowercase() }
    }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(labelPrefix, style = MaterialTheme.typography.labelLarge)

        SearchableDropdownField(
            label = if (isBn) "বিভাগ (Division)" else "Division",
            options = divisionOptions.map { it.first to (if (isBn) "${it.second} (${it.first})" else it.first) },
            selectedKey = value.division,
            onSelect = { newDiv ->
                val firstDist = BangladeshGeography.divisions
                    .firstOrNull { it.nameEn.equals(newDiv, ignoreCase = true) }
                    ?.districts?.firstOrNull()?.nameEn
                    ?: dynamicLocations.firstOrNull {
                        it.levelEnum == LocationLevel.DISTRICT &&
                            it.divisionName.equals(newDiv, ignoreCase = true)
                    }?.nameEn.orEmpty()
                onChange(
                    value.copy(
                        division = newDiv,
                        district = firstDist,
                        upazila = "",
                        union = "",
                        area = firstDist,
                    )
                )
            },
        )

        SearchableDropdownField(
            label = if (isBn) "জেলা (District)" else "District",
            options = districtOptions.map { it.first to (if (isBn) "${it.second} (${it.first})" else it.first) },
            selectedKey = value.district,
            onSelect = { newDist ->
                onChange(
                    value.copy(
                        district = newDist,
                        upazila = "",
                        union = "",
                        area = newDist,
                    )
                )
            },
        )

        if (upazilaOptions.isNotEmpty()) {
            SearchableDropdownField(
                label = if (isBn) "উপজেলা / থানা (Upazila)" else "Upazila / Thana",
                options = upazilaOptions.map { it.first to (if (isBn) "${it.second} (${it.first})" else it.first) },
                selectedKey = value.upazila,
                onSelect = { newUp ->
                    onChange(value.copy(upazila = newUp, area = newUp))
                },
            )
        } else {
            OutlinedTextField(
                value = value.upazila,
                onValueChange = { onChange(value.copy(upazila = it.take(80))) },
                label = { Text(if (isBn) "উপজেলা / থানা (ঐচ্ছিক)" else "Upazila / Thana (optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        if (unionOptions.isNotEmpty()) {
            SearchableDropdownField(
                label = if (isBn) "ইউনিয়ন / ওয়ার্ড (Union)" else "Union / Ward",
                options = unionOptions.map { it.first to (if (isBn) "${it.second} (${it.first})" else it.first) },
                selectedKey = value.union,
                onSelect = { newUnion ->
                    onChange(value.copy(union = newUnion, area = newUnion))
                },
            )
        }

        OutlinedTextField(
            value = value.area,
            onValueChange = { onChange(value.copy(area = it.take(80))) },
            label = { Text(if (isBn) "এলাকা / বাজার / ওয়ার্ড" else "Area / Market / Ward") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SearchableDropdownField(
    label: String,
    options: List<Pair<String, String>>,
    selectedKey: String,
    onSelect: (String) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    val displayText = options.firstOrNull { it.first.equals(selectedKey, ignoreCase = true) }?.second ?: selectedKey

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded },
    ) {
        OutlinedTextField(
            value = displayText,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(MenuAnchorType.PrimaryNotEditable),
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            options.forEach { (key, text) ->
                DropdownMenuItem(
                    text = { Text(text) },
                    onClick = {
                        onSelect(key)
                        expanded = false
                    },
                )
            }
        }
    }
}
