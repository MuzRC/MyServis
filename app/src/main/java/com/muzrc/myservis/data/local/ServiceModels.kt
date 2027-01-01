package com.muzrc.myservis.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.muzrc.myservis.data.prefs.AppLanguage
import java.util.Calendar

enum class ServiceCategory(
    val label: String,
    val labelEn: String,
    val defaultKmInterval: Int,
    val defaultMonthInterval: Int,
    val trackHealth: Boolean
) {
    MINYAK_ENJIN("Minyak Enjin", "Engine Oil", 10000, 6, true),
    GEARBOX("Minyak Gearbox", "Gearbox Oil", 40000, 24, true),
    TIMING_BELT("Timing Belt & Belting", "Timing Belt & Belts", 100000, 24, true),
    BATERI("Bateri", "Battery", 0, 20, true),
    TAYAR("Tayar", "Tires", 50000, 48, true),
    BREK("Pad Brek", "Brake Pads", 40000, 24, true),
    SERVIS_MAJOR("Servis Major", "Major Service", 40000, 24, false),
    PEMBAIKAN("Pembaikan", "Repair", 0, 0, false),
    LAIN_LAIN("Lain-lain", "Others", 0, 0, false);

    fun localizedLabel(lang: AppLanguage): String =
        if (lang == AppLanguage.MS) label else labelEn

    companion object {
        fun fromNameOrLabel(value: String?): ServiceCategory {
            if (value.isNullOrBlank()) return MINYAK_ENJIN
            return entries.firstOrNull {
                it.name.equals(value.trim(), true) ||
                    it.label.equals(value.trim(), true) ||
                    it.labelEn.equals(value.trim(), true)
            } ?: when {
                value.contains("timing", true) || value.contains("belt", true) || value.contains("belting", true) ||
                    value.contains("serpentine", true) || value.contains("tensioner", true) -> TIMING_BELT
                value.contains("minyak", true) && value.contains("gear", true) -> GEARBOX
                value.contains("gearbox", true) || value.contains("transmission", true) -> GEARBOX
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

enum class BeltSubCategory(
    val labelMs: String,
    val labelEn: String
) {
    TIMING_BELT("Timing Belt", "Timing Belt"),
    TIMING_BELT_KIT("Set Timing Belt (Kit)", "Timing Belt Kit (Set)"),
    FAN_BELT("Fan Belt / Serpentine Belt", "Fan / Serpentine Belt"),
    AIRCOND_BELT("Belt Aircond (A/C)", "Aircond Belt (A/C)"),
    ALTERNATOR_BELT("Belt Alternator", "Alternator Belt"),
    POWER_STEERING_BELT("Belt Power Steering", "Power Steering Belt"),
    TENSIONER_BEARING("Bearing Tensioner & Idler", "Tensioner & Idler Bearing"),
    WATER_PUMP_SEAL("Water Pump & Oil Seal", "Water Pump & Oil Seal"),
    CVT_V_BELT("Belt CVT / V-Belt (Skuter)", "CVT / V-Belt (Scooter)");

    fun localizedLabel(lang: AppLanguage): String =
        if (lang == AppLanguage.MS) labelMs else labelEn
}

data class ServiceTemplate(
    val name: String,
    val nameEn: String,
    val defaultTitle: String,
    val defaultTitleEn: String,
    val category: ServiceCategory,
    val defaultNotes: String,
    val defaultNotesEn: String
) {
    fun localizedName(lang: AppLanguage): String =
        if (lang == AppLanguage.MS) name else nameEn

    fun localizedTitle(lang: AppLanguage): String =
        if (lang == AppLanguage.MS) defaultTitle else defaultTitleEn

    fun localizedNotes(lang: AppLanguage): String =
        if (lang == AppLanguage.MS) defaultNotes else defaultNotesEn
}

object ServiceTemplates {
    val list = listOf(
        ServiceTemplate(
            name = "Servis Minor",
            nameEn = "Minor Service",
            defaultTitle = "Servis Minor (Minyak Enjin & Oil Filter)",
            defaultTitleEn = "Minor Service (Engine Oil & Filter)",
            category = ServiceCategory.MINYAK_ENJIN,
            defaultNotes = "Tukar minyak enjin, oil filter & pemeriksaan asas.",
            defaultNotesEn = "Engine oil change, oil filter replacement & basic inspection."
        ),
        ServiceTemplate(
            name = "Timing Belt",
            nameEn = "Timing Belt",
            defaultTitle = "Tukar Timing Belt & Belting",
            defaultTitleEn = "Timing Belt & Belting Replacement",
            category = ServiceCategory.TIMING_BELT,
            defaultNotes = "Timing Belt",
            defaultNotesEn = "Timing Belt"
        ),
        ServiceTemplate(
            name = "Servis Major",
            nameEn = "Major Service",
            defaultTitle = "Servis Major Berkala",
            defaultTitleEn = "Scheduled Major Service",
            category = ServiceCategory.SERVIS_MAJOR,
            defaultNotes = "Minyak enjin, spark plug, air filter, minyak brek & pemeriksaan penuh.",
            defaultNotesEn = "Engine oil, spark plugs, air filter, brake fluid & full inspection."
        ),
        ServiceTemplate(
            name = "Minyak Gearbox",
            nameEn = "Gearbox Oil",
            defaultTitle = "Tukar Minyak Gearbox (ATF/CVTF)",
            defaultTitleEn = "Gearbox Oil Change (ATF/CVTF)",
            category = ServiceCategory.GEARBOX,
            defaultNotes = "Tukar minyak transmisi & gasket/filter jika perlu.",
            defaultNotesEn = "Transmission fluid replacement & gasket/filter check."
        ),
        ServiceTemplate(
            name = "Tukar Bateri",
            nameEn = "Battery",
            defaultTitle = "Tukar Bateri Kenderaan",
            defaultTitleEn = "Battery Replacement",
            category = ServiceCategory.BATERI,
            defaultNotes = "Tukar bateri baharu & simpan resit untuk waranti.",
            defaultNotesEn = "New vehicle battery replacement & keep receipt for warranty."
        ),
        ServiceTemplate(
            name = "Tukar Tayar",
            nameEn = "Tires",
            defaultTitle = "Tukar Tayar & Alignment/Balancing",
            defaultTitleEn = "Tire Replacement & Alignment/Balancing",
            category = ServiceCategory.TAYAR,
            defaultNotes = "Tukar tayar baharu, balancing & wheel alignment.",
            defaultNotesEn = "New tire replacement, wheel balancing & alignment."
        ),
        ServiceTemplate(
            name = "Pad Brek",
            nameEn = "Brake Pads",
            defaultTitle = "Tukar Pad Brek",
            defaultTitleEn = "Brake Pads Replacement",
            category = ServiceCategory.BREK,
            defaultNotes = "Tukar pad brek depan/belakang & periksa disc rotor.",
            defaultNotesEn = "Front/rear brake pad replacement & disc rotor inspection."
        )
    )
}

enum class VehicleAgeCategory {
    NEW,      // < 5 years
    MID_AGE,  // 5 - 10 years
    OLDER,    // 11 - 19 years
    CLASSIC   // >= 20 years
}

data class VehicleAgeInfo(
    val years: Int,
    val months: Int,
    val category: VehicleAgeCategory
)

@Entity(tableName = "vehicles")
data class VehicleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val plateNumber: String,
    val vehicleType: String = "Kereta",
    val currentOdometer: Int = 0,
    val defaultIntervalMonths: Int = 6,
    val defaultIntervalKm: Int = 10000,
    val registrationDateMillis: Long? = null,
    val roadtaxExpiryMillis: Long? = null,
    val insuranceExpiryMillis: Long? = null,
    val roadtaxSnoozedUntilMillis: Long? = null,
    val insuranceSnoozedUntilMillis: Long? = null,
    val createdAt: Long = System.currentTimeMillis()
) {
    fun computeAgeInfo(nowMillis: Long = System.currentTimeMillis()): VehicleAgeInfo? {
        val regMillis = registrationDateMillis ?: return null
        if (regMillis <= 0L) return null
        val nowCal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val regCal = Calendar.getInstance().apply { timeInMillis = regMillis }
        if (regCal.after(nowCal)) {
            return VehicleAgeInfo(0, 0, VehicleAgeCategory.NEW)
        }
        var years = nowCal.get(Calendar.YEAR) - regCal.get(Calendar.YEAR)
        var months = nowCal.get(Calendar.MONTH) - regCal.get(Calendar.MONTH)
        if (nowCal.get(Calendar.DAY_OF_MONTH) < regCal.get(Calendar.DAY_OF_MONTH)) {
            months -= 1
        }
        if (months < 0) {
            years -= 1
            months += 12
        }
        years = years.coerceAtLeast(0)
        months = months.coerceAtLeast(0)
        val cat = when {
            years < 5 -> VehicleAgeCategory.NEW
            years <= 10 -> VehicleAgeCategory.MID_AGE
            years <= 19 -> VehicleAgeCategory.OLDER
            else -> VehicleAgeCategory.CLASSIC
        }
        return VehicleAgeInfo(years = years, months = months, category = cat)
    }
}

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
    @ColumnInfo(defaultValue = "0.0") val partsCostRm: Double = 0.0,
    @ColumnInfo(defaultValue = "0.0") val laborCostRm: Double = 0.0,
    val workshopName: String = "",
    val notes: String = "",
    val receiptImagePath: String? = null,
    val nextServiceDateMillis: Long? = null,
    val nextServiceOdometerKm: Int? = null,
    val snoozedUntilMillis: Long? = null,
    val reminderCompleted: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)
