package com.muzrc.myservis.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

enum class ServiceCategory(
    val label: String,
    val defaultKmInterval: Int,
    val defaultMonthInterval: Int,
    val trackHealth: Boolean
) {
    MINYAK_ENJIN("Minyak Enjin", 10000, 6, true),
    GEARBOX("Minyak Gearbox", 40000, 24, true),
    BATERI("Bateri", 0, 20, true),
    TAYAR("Tayar", 50000, 48, true),
    BREK("Pad Brek", 40000, 24, true),
    SERVIS_MAJOR("Servis Major", 40000, 24, false),
    PEMBAIKAN("Pembaikan", 0, 0, false),
    LAIN_LAIN("Lain-lain", 0, 0, false);

    companion object {
        fun fromNameOrLabel(value: String?): ServiceCategory {
            if (value.isNullOrBlank()) return MINYAK_ENJIN
            return entries.firstOrNull {
                it.name.equals(value.trim(), true) || it.label.equals(value.trim(), true)
            } ?: when {
                value.contains("minyak", true) && value.contains("gear", true) -> GEARBOX
                value.contains("atf", true) || value.contains("cvtf", true) -> GEARBOX
                value.contains("bateri", true) || value.contains("battery", true) -> BATERI
                value.contains("tayar", true) || value.contains("tyre", true) || value.contains("tire", true) -> TAYAR
                value.contains("brek", true) || value.contains("brake", true) -> BREK
                value.contains("major", true) -> SERVIS_MAJOR
                value.contains("baiki", true) || value.contains("repair", true) -> PEMBAIKAN
                value.contains("enjin", true) || value.contains("engine", true) || value.contains("oil", true) -> MINYAK_ENJIN
                else -> LAIN_LAIN
            }
        }
    }
}

data class ServiceTemplate(
    val name: String,
    val defaultTitle: String,
    val category: ServiceCategory,
    val defaultNotes: String
)

object ServiceTemplates {
    val list = listOf(
        ServiceTemplate("Servis Minor", "Servis Minor (Minyak Enjin & Oil Filter)", ServiceCategory.MINYAK_ENJIN, "Tukar minyak enjin, oil filter & pemeriksaan asas."),
        ServiceTemplate("Servis Major", "Servis Major Berkala", ServiceCategory.SERVIS_MAJOR, "Minyak enjin, spark plug, air filter, minyak brek & pemeriksaan penuh."),
        ServiceTemplate("Minyak Gearbox", "Tukar Minyak Gearbox (ATF/CVTF)", ServiceCategory.GEARBOX, "Tukar minyak transmisi & gasket/filter jika perlu."),
        ServiceTemplate("Tukar Bateri", "Tukar Bateri Kenderaan", ServiceCategory.BATERI, "Tukar bateri baharu & simpan resit untuk waranti."),
        ServiceTemplate("Tukar Tayar", "Tukar Tayar & Alignment/Balancing", ServiceCategory.TAYAR, "Tukar tayar baharu, balancing & wheel alignment."),
        ServiceTemplate("Pad Brek", "Tukar Pad Brek", ServiceCategory.BREK, "Tukar pad brek depan/belakang & periksa disc rotor.")
    )
}

@Entity(tableName = "vehicles")
data class VehicleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val plateNumber: String,
    val vehicleType: String = "Kereta",
    val currentOdometer: Int = 0,
    val defaultIntervalMonths: Int = 6,
    val defaultIntervalKm: Int = 10000,
    val roadtaxExpiryMillis: Long? = null,
    val insuranceExpiryMillis: Long? = null,
    val roadtaxSnoozedUntilMillis: Long? = null,
    val insuranceSnoozedUntilMillis: Long? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "service_records",
    foreignKeys = [
        ForeignKey(
            entity = VehicleEntity::class,
            parentColumns = ["id"],
            childColumns = ["vehicleId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("vehicleId"), Index("serviceDateMillis")]
)
data class ServiceRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val vehicleId: Long,
    val title: String,
    val category: String = ServiceCategory.MINYAK_ENJIN.name,
    val serviceDateMillis: Long,
    val odometerKm: Int,
    val costRm: Double,
    val workshopName: String = "",
    val notes: String = "",
    val receiptImagePath: String? = null,
    val nextServiceDateMillis: Long? = null,
    val nextServiceOdometerKm: Int? = null,
    val snoozedUntilMillis: Long? = null,
    val reminderCompleted: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)
