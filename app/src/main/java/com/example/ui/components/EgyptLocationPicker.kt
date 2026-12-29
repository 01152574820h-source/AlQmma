package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.EgyptLocations
import com.example.data.StudentLocation
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.QimmaGold

/**
 * Reusable cascading location selector covering ALL 27 Egyptian Governorates,
 * searchable centers/districts (including الواسطى in بني سويف), and suggested
 * secondary schools + custom school input.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EgyptLocationPicker(
    location: StudentLocation,
    onLocationChange: (StudentLocation) -> Unit,
    modifier: Modifier = Modifier,
) {
    val governorates = remember { EgyptLocations.governorateNames() }
    var govExpanded by remember { mutableStateOf(false) }
    var govQuery by remember { mutableStateOf("") }
    var distExpanded by remember { mutableStateOf(false) }
    var distQuery by remember { mutableStateOf("") }

    val filteredGovs = remember(govQuery) {
        val q = govQuery.trim()
        if (q.isEmpty()) governorates else governorates.filter { it.contains(q, ignoreCase = true) }
    }
    val districts = remember(location.governorate) {
        EgyptLocations.districtsFor(location.governorate)
    }
    val filteredDistricts = remember(districts, distQuery) {
        val q = distQuery.trim()
        if (q.isEmpty()) districts else districts.filter { it.contains(q, ignoreCase = true) }
    }
    val suggestedSchools = remember(location.district) {
        EgyptLocations.schoolsFor(location.district)
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.LocationOn,
                contentDescription = null,
                tint = QimmaGold,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = "المحافظة والمركز والمدرسة (للانضمام لجروب مدرستك الحقيقي)",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
            )
        }

        // Governorate searchable dropdown (ALL 27 governorates)
        ExposedDropdownMenuBox(
            expanded = govExpanded,
            onExpandedChange = {
                govExpanded = !govExpanded
                if (!govExpanded) govQuery = ""
            },
            modifier = Modifier.fillMaxWidth(),
        ) {
            OutlinedTextField(
                value = location.governorate,
                onValueChange = {},
                readOnly = true,
                label = { Text("اختر المحافظة (27 محافظة)") },
                placeholder = { Text("مثال: بني سويف") },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = govExpanded) },
                singleLine = true,
                modifier = Modifier
                    .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                    .fillMaxWidth()
                    .testTag("location_governorate_dropdown"),
            )
            ExposedDropdownMenu(
                expanded = govExpanded,
                onDismissRequest = {
                    govExpanded = false
                    govQuery = ""
                },
            ) {
                OutlinedTextField(
                    value = govQuery,
                    onValueChange = { govQuery = it },
                    placeholder = { Text("ابحث عن محافظة...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    trailingIcon = {
                        if (govQuery.isNotEmpty()) {
                            IconButton(onClick = { govQuery = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "مسح", modifier = Modifier.size(16.dp))
                            }
                        }
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                        .testTag("location_gov_search_input"),
                )
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                if (filteredGovs.isEmpty()) {
                    DropdownMenuItem(
                        text = { Text("لا توجد محافظة مطابقة") },
                        onClick = {},
                        enabled = false,
                    )
                } else {
                    filteredGovs.forEach { gov ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = gov,
                                    fontWeight = if (gov == location.governorate) FontWeight.Bold else FontWeight.Normal,
                                )
                            },
                            onClick = {
                                val firstDist = EgyptLocations.districtsFor(gov).firstOrNull().orEmpty()
                                onLocationChange(
                                    location.copy(governorate = gov, district = firstDist, schoolName = "")
                                )
                                govExpanded = false
                                govQuery = ""
                                distQuery = ""
                            },
                        )
                    }
                }
            }
        }

        // District / Center searchable dropdown
        ExposedDropdownMenuBox(
            expanded = distExpanded,
            onExpandedChange = {
                if (districts.isNotEmpty()) {
                    distExpanded = !distExpanded
                    if (!distExpanded) distQuery = ""
                }
            },
            modifier = Modifier.fillMaxWidth(),
        ) {
            OutlinedTextField(
                value = location.district,
                onValueChange = {},
                readOnly = true,
                enabled = districts.isNotEmpty(),
                label = { Text("اختر المركز / القسم (${districts.size})") },
                placeholder = { Text("مثال: الواسطى") },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = distExpanded) },
                singleLine = true,
                modifier = Modifier
                    .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                    .fillMaxWidth()
                    .testTag("location_district_dropdown"),
            )
            ExposedDropdownMenu(
                expanded = distExpanded,
                onDismissRequest = {
                    distExpanded = false
                    distQuery = ""
                },
            ) {
                OutlinedTextField(
                    value = distQuery,
                    onValueChange = { distQuery = it },
                    placeholder = { Text("ابحث عن مركز أو قسم...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    trailingIcon = {
                        if (distQuery.isNotEmpty()) {
                            IconButton(onClick = { distQuery = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "مسح", modifier = Modifier.size(16.dp))
                            }
                        }
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                        .testTag("location_district_search_input"),
                )
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                if (filteredDistricts.isEmpty()) {
                    DropdownMenuItem(
                        text = { Text("لا يوجد مركز مطابق") },
                        onClick = {},
                        enabled = false,
                    )
                } else {
                    filteredDistricts.forEach { dist ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = dist,
                                    fontWeight = if (dist == location.district) FontWeight.Bold else FontWeight.Normal,
                                )
                            },
                            onClick = {
                                onLocationChange(location.copy(district = dist, schoolName = ""))
                                distExpanded = false
                                distQuery = ""
                            },
                        )
                    }
                }
            }
        }

        // Quick chips for popular centers inside selected governorate
        if (districts.isNotEmpty()) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(districts.take(10)) { dist ->
                    FilterChip(
                        selected = location.district == dist,
                        onClick = { onLocationChange(location.copy(district = dist, schoolName = "")) },
                        label = { Text(dist) },
                        modifier = Modifier.heightIn(min = 48.dp),
                    )
                }
            }
        }

        // Suggested real secondary schools for the selected district
        if (suggestedSchools.isNotEmpty()) {
            Text(
                text = "مدارس مقترحة في مركز ${location.district} (اضغط للاختيار السريع):",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(suggestedSchools) { school ->
                    FilterChip(
                        selected = location.schoolName.trim() == school,
                        onClick = { onLocationChange(location.copy(schoolName = school)) },
                        label = { Text(school) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.School,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                        },
                        modifier = Modifier.heightIn(min = 48.dp),
                    )
                }
            }
        }

        OutlinedTextField(
            value = location.schoolName,
            onValueChange = { onLocationChange(location.copy(schoolName = it)) },
            label = { Text("أو اكتب اسم مدرستك يدوياً") },
            placeholder = { Text("مثال: مدرسة الواسطى الثانوية بنين") },
            leadingIcon = { Icon(Icons.Rounded.School, contentDescription = null) },
            trailingIcon = {
                if (location.schoolName.isNotEmpty()) {
                    IconButton(onClick = { onLocationChange(location.copy(schoolName = "")) }) {
                        Icon(Icons.Rounded.Close, contentDescription = "مسح اسم المدرسة")
                    }
                }
            },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("location_school_input"),
        )

        if (location.isComplete) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = AccentEmerald.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, AccentEmerald.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = if (location.schoolName.isNotBlank()) {
                        "سيتم إظهار جروباتك الحقيقية: «${location.schoolName}» + مركز ${location.district} + محافظة ${location.governorate} ✓"
                    } else {
                        "سيتم إظهار جروباتك الحقيقية: مركز ${location.district} + محافظة ${location.governorate} ✓"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = AccentEmerald,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(10.dp),
                )
            }
        }
    }
}
