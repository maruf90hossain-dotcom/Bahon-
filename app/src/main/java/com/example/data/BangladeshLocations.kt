package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class LocationLevel(val wireValue: String, val labelEn: String, val labelBn: String) {
    DIVISION("division", "Division", "বিভাগ"),
    DISTRICT("district", "District", "জেলা"),
    UPAZILA("upazila", "Upazila / Thana", "উপজেলা / থানা"),
    UNION("union", "Union / Ward", "ইউনিয়ন / ওয়ার্ড"),
    AREA("area", "Area / Hub", "এলাকা / বাজার");

    companion object {
        fun fromWire(raw: String?): LocationLevel =
            entries.firstOrNull { it.wireValue == raw } ?: AREA
    }
}

@Keep
@IgnoreExtraProperties
data class LocationNode(
    @DocumentId val id: String = "",
    val level: String = LocationLevel.AREA.wireValue,
    val nameEn: String = "",
    val nameBn: String = "",
    val parentId: String = "",
    val divisionName: String = "",
    val districtName: String = "",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val levelEnum: LocationLevel get() = LocationLevel.fromWire(level)
}

data class StaticDivision(
    val id: String,
    val nameEn: String,
    val nameBn: String,
    val districts: List<StaticDistrict>,
)

data class StaticDistrict(
    val id: String,
    val nameEn: String,
    val nameBn: String,
    val divisionId: String,
    val divisionEn: String,
    val sampleUpazilas: List<StaticPlace> = emptyList(),
)

data class StaticPlace(
    val nameEn: String,
    val nameBn: String,
)

/**
 * Real administrative divisions and all 64 districts of Bangladesh (no fake records).
 * Additional upazilas, unions, and areas can be added dynamically in Firestore `locations`
 * by an Admin without changing application code.
 */
object BangladeshGeography {
    val divisions: List<StaticDivision> = listOf(
        StaticDivision(
            id = "div_dhaka",
            nameEn = "Dhaka",
            nameBn = "ঢাকা",
            districts = listOf(
                StaticDistrict("dist_dhaka", "Dhaka", "ঢাকা", "div_dhaka", "Dhaka", listOf(
                    StaticPlace("Dhanmondi", "ধানমন্ডি"),
                    StaticPlace("Mirpur", "মিরপুর"),
                    StaticPlace("Uttara", "উত্তরা"),
                    StaticPlace("Motijheel", "মতিঝিল"),
                    StaticPlace("Tejgaon", "তেজগাঁও"),
                    StaticPlace("Jatrabari", "যাত্রাবাড়ী"),
                    StaticPlace("Savar", "সাভার"),
                    StaticPlace("Keraniganj", "কেরানীগঞ্জ"),
                    StaticPlace("Dhamrai", "ধামরাই"),
                    StaticPlace("Dohar", "দোহার"),
                    StaticPlace("Nawabganj", "নবাবগঞ্জ"),
                )),
                StaticDistrict("dist_narayanganj", "Narayanganj", "নারায়ণগঞ্জ", "div_dhaka", "Dhaka", listOf(
                    StaticPlace("Narayanganj Sadar", "নারায়ণগঞ্জ সদর"),
                    StaticPlace("Fatullah", "ফতুল্লা"),
                    StaticPlace("Godenail", "গোদনাইল"),
                    StaticPlace("Signboard", "সাইনবোর্ড"),
                    StaticPlace("Siddhirganj", "সিদ্ধিরগঞ্জ"),
                    StaticPlace("Bandar", "বন্দর"),
                    StaticPlace("Rupganj", "রূপগঞ্জ"),
                    StaticPlace("Sonargaon", "সোনারগাঁও"),
                    StaticPlace("Araihazar", "আড়াইহাজার"),
                )),
                StaticDistrict("dist_gazipur", "Gazipur", "গাজীপুর", "div_dhaka", "Dhaka", listOf(
                    StaticPlace("Gazipur Sadar", "গাজীপুর সদর"),
                    StaticPlace("Tongi", "টঙ্গী"),
                    StaticPlace("Kaliakair", "কালিয়াকৈর"),
                    StaticPlace("Sreepur", "শ্রীপুর"),
                    StaticPlace("Kapasia", "কাপাসিয়া"),
                    StaticPlace("Kaliganj", "কালীগঞ্জ"),
                )),
                StaticDistrict("dist_munshiganj", "Munshiganj", "মুন্সীগঞ্জ", "div_dhaka", "Dhaka", listOf(
                    StaticPlace("Munshiganj Sadar", "মুন্সীগঞ্জ সদর"),
                    StaticPlace("Sreenagar", "শ্রীনগর"),
                    StaticPlace("Sirajdikhan", "সিরাজদিখান"),
                    StaticPlace("Lohajang", "লৌহজং"),
                    StaticPlace("Tongibari", "টংগীবাড়ি"),
                    StaticPlace("Gazaria", "গজারিয়া"),
                )),
                StaticDistrict("dist_narsingdi", "Narsingdi", "নরসিংদী", "div_dhaka", "Dhaka", listOf(
                    StaticPlace("Narsingdi Sadar", "নরসিংদী সদর"),
                    StaticPlace("Palash", "পলাশ"),
                    StaticPlace("Shibpur", "শিবপুর"),
                    StaticPlace("Belabo", "বেলাবো"),
                    StaticPlace("Raipura", "রায়পুরা"),
                    StaticPlace("Monohardi", "মনোহরদী"),
                )),
                StaticDistrict("dist_manikganj", "Manikganj", "মানিকগঞ্জ", "div_dhaka", "Dhaka", listOf(
                    StaticPlace("Manikganj Sadar", "মানিকগঞ্জ সদর"),
                    StaticPlace("Singair", "সিংগাইর"),
                    StaticPlace("Saturia", "সাটুরিয়া"),
                    StaticPlace("Shivalaya", "শিবালয়"),
                )),
                StaticDistrict("dist_tangail", "Tangail", "টাঙ্গাইল", "div_dhaka", "Dhaka", listOf(
                    StaticPlace("Tangail Sadar", "টাঙ্গাইল সদর"),
                    StaticPlace("Mirzapur", "মির্জাপুর"),
                    StaticPlace("Kalihati", "কালিহাতী"),
                    StaticPlace("Ghatail", "ঘাটাইল"),
                    StaticPlace("Madhupur", "মধুপুর"),
                )),
                StaticDistrict("dist_faridpur", "Faridpur", "ফরিদপুর", "div_dhaka", "Dhaka", listOf(
                    StaticPlace("Faridpur Sadar", "ফরিদপুর সদর"),
                    StaticPlace("Bhanga", "ভাঙ্গা"),
                    StaticPlace("Boalmari", "বোয়ালমারী"),
                    StaticPlace("Madhukhali", "মধুখালী"),
                )),
                StaticDistrict("dist_gopalganj", "Gopalganj", "গোপালগঞ্জ", "div_dhaka", "Dhaka", listOf(
                    StaticPlace("Gopalganj Sadar", "গোপালগঞ্জ সদর"),
                    StaticPlace("Tungipara", "টুঙ্গিপাড়া"),
                    StaticPlace("Muksudpur", "মুকসুদপুর"),
                )),
                StaticDistrict("dist_madaripur", "Madaripur", "মাদারীপুর", "div_dhaka", "Dhaka", listOf(
                    StaticPlace("Madaripur Sadar", "মাদারীপুর সদর"),
                    StaticPlace("Shibchar", "শিবচর"),
                    StaticPlace("Kalkini", "কালকিনি"),
                )),
                StaticDistrict("dist_rajbari", "Rajbari", "রাজবাড়ী", "div_dhaka", "Dhaka", listOf(
                    StaticPlace("Rajbari Sadar", "রাজবাড়ী সদর"),
                    StaticPlace("Goalanda", "গোয়ালন্দ"),
                    StaticPlace("Pangsha", "পাংশা"),
                )),
                StaticDistrict("dist_shariatpur", "Shariatpur", "শরীয়তপুর", "div_dhaka", "Dhaka", listOf(
                    StaticPlace("Shariatpur Sadar", "শরীয়তপুর সদর"),
                    StaticPlace("Zajira", "জাজিরা"),
                    StaticPlace("Naria", "নড়িয়া"),
                )),
                StaticDistrict("dist_kishoreganj", "Kishoreganj", "কিশোরগঞ্জ", "div_dhaka", "Dhaka", listOf(
                    StaticPlace("Kishoreganj Sadar", "কিশোরগঞ্জ সদর"),
                    StaticPlace("Bhairab", "ভৈরব"),
                    StaticPlace("Bajitpur", "বাজিতপুর"),
                )),
            ),
        ),
        StaticDivision(
            id = "div_chattogram",
            nameEn = "Chattogram",
            nameBn = "চট্টগ্রাম",
            districts = listOf(
                StaticDistrict("dist_chattogram", "Chattogram", "চট্টগ্রাম", "div_chattogram", "Chattogram", listOf(
                    StaticPlace("Agrabad", "আগ্রাবাদ"),
                    StaticPlace("Patenga", "পতেঙ্গা"),
                    StaticPlace("Sitakunda", "সীতাকুণ্ড"),
                    StaticPlace("Patiya", "পটিয়া"),
                    StaticPlace("Hathazari", "হাটহাজারী"),
                )),
                StaticDistrict("dist_coxs_bazar", "Cox's Bazar", "কক্সবাজার", "div_chattogram", "Chattogram", listOf(
                    StaticPlace("Cox's Bazar Sadar", "কক্সবাজার সদর"),
                    StaticPlace("Teknaf", "টেকনাফ"),
                    StaticPlace("Ukhiya", "উখিয়া"),
                    StaticPlace("Chakaria", "চকরিয়া"),
                )),
                StaticDistrict("dist_cumilla", "Cumilla", "কুমিল্লা", "div_chattogram", "Chattogram", listOf(
                    StaticPlace("Cumilla Sadar", "কুমিল্লা সদর"),
                    StaticPlace("Daudkandi", "দাউদকান্দি"),
                    StaticPlace("Chauddagram", "চৌদ্দগ্রাম"),
                    StaticPlace("Laksam", "লাকসাম"),
                )),
                StaticDistrict("dist_feni", "Feni", "ফেনী", "div_chattogram", "Chattogram", listOf(
                    StaticPlace("Feni Sadar", "ফেনী সদর"),
                    StaticPlace("Chhagalnaiya", "ছাগলনাইয়া"),
                    StaticPlace("Daganbhuiyan", "দাগনভূঞা"),
                )),
                StaticDistrict("dist_brahmanbaria", "Brahmanbaria", "ব্রাহ্মণবাড়িয়া", "div_chattogram", "Chattogram", listOf(
                    StaticPlace("Brahmanbaria Sadar", "ব্রাহ্মণবাড়িয়া সদর"),
                    StaticPlace("Ashuganj", "আশুগঞ্জ"),
                    StaticPlace("Kasba", "কসবা"),
                )),
                StaticDistrict("dist_chandpur", "Chandpur", "চাঁদপুর", "div_chattogram", "Chattogram", listOf(
                    StaticPlace("Chandpur Sadar", "চাঁদপুর সদর"),
                    StaticPlace("Hajiganj", "হাজীগঞ্জ"),
                    StaticPlace("Matlab", "মতলব"),
                )),
                StaticDistrict("dist_lakshmipur", "Lakshmipur", "লক্ষ্মীপুর", "div_chattogram", "Chattogram"),
                StaticDistrict("dist_noakhali", "Noakhali", "নোয়াখালী", "div_chattogram", "Chattogram", listOf(
                    StaticPlace("Noakhali Sadar", "নোয়াখালী সদর"),
                    StaticPlace("Begumganj", "বেগমগঞ্জ"),
                    StaticPlace("Companiganj", "কোম্পানীগঞ্জ"),
                )),
                StaticDistrict("dist_bandarban", "Bandarban", "বান্দরবান", "div_chattogram", "Chattogram"),
                StaticDistrict("dist_khagrachhari", "Khagrachhari", "খাগড়াছড়ি", "div_chattogram", "Chattogram"),
                StaticDistrict("dist_rangamati", "Rangamati", "রাঙ্গামাটি", "div_chattogram", "Chattogram"),
            ),
        ),
        StaticDivision(
            id = "div_rajshahi",
            nameEn = "Rajshahi",
            nameBn = "রাজশাহী",
            districts = listOf(
                StaticDistrict("dist_rajshahi", "Rajshahi", "রাজশাহী", "div_rajshahi", "Rajshahi", listOf(
                    StaticPlace("Boalia", "বোয়ালিয়া"),
                    StaticPlace("Motihar", "মতিহার"),
                    StaticPlace("Paba", "পবা"),
                    StaticPlace("Godagari", "গোদাগাড়ী"),
                )),
                StaticDistrict("dist_bogura", "Bogura", "বগুড়া", "div_rajshahi", "Rajshahi", listOf(
                    StaticPlace("Bogura Sadar", "বগুড়া সদর"),
                    StaticPlace("Sherpur", "শেরপুর"),
                    StaticPlace("Shajahanpur", "শাজাহানপুর"),
                )),
                StaticDistrict("dist_pabna", "Pabna", "পাবনা", "div_rajshahi", "Rajshahi", listOf(
                    StaticPlace("Pabna Sadar", "পাবনা সদর"),
                    StaticPlace("Ishwardi", "ঈশ্বরদী"),
                )),
                StaticDistrict("dist_sirajganj", "Sirajganj", "সিরাজগঞ্জ", "div_rajshahi", "Rajshahi", listOf(
                    StaticPlace("Sirajganj Sadar", "সিরাজগঞ্জ সদর"),
                    StaticPlace("Ullapara", "উল্লাপাড়া"),
                )),
                StaticDistrict("dist_natore", "Natore", "নাটোর", "div_rajshahi", "Rajshahi"),
                StaticDistrict("dist_naogaon", "Naogaon", "নওগাঁ", "div_rajshahi", "Rajshahi"),
                StaticDistrict("dist_chapainawabganj", "Chapainawabganj", "চাঁপাইনবাবগঞ্জ", "div_rajshahi", "Rajshahi"),
                StaticDistrict("dist_joypurhat", "Joypurhat", "জয়পুরহাট", "div_rajshahi", "Rajshahi"),
            ),
        ),
        StaticDivision(
            id = "div_khulna",
            nameEn = "Khulna",
            nameBn = "খুলনা",
            districts = listOf(
                StaticDistrict("dist_khulna", "Khulna", "খুলনা", "div_khulna", "Khulna", listOf(
                    StaticPlace("Khulna Sadar", "খুলনা সদর"),
                    StaticPlace("Sonadanga", "সোনাডাঙ্গা"),
                    StaticPlace("Daulatpur", "দৌলতপুর"),
                )),
                StaticDistrict("dist_jashore", "Jashore", "যশোর", "div_khulna", "Khulna", listOf(
                    StaticPlace("Jashore Sadar", "যশোর সদর"),
                    StaticPlace("Benapole", "বেনাপোল"),
                )),
                StaticDistrict("dist_satkhira", "Satkhira", "সাতক্ষীরা", "div_khulna", "Khulna"),
                StaticDistrict("dist_bagerhat", "Bagerhat", "বাগেরহাট", "div_khulna", "Khulna", listOf(
                    StaticPlace("Bagerhat Sadar", "বাগেরহাট সদর"),
                    StaticPlace("Mongla", "মোংলা"),
                )),
                StaticDistrict("dist_kushtia", "Kushtia", "কুষ্টিয়া", "div_khulna", "Khulna"),
                StaticDistrict("dist_jhenaidah", "Jhenaidah", "ঝিনাইদহ", "div_khulna", "Khulna"),
                StaticDistrict("dist_chuadanga", "Chuadanga", "চুয়াডাঙ্গা", "div_khulna", "Khulna"),
                StaticDistrict("dist_magura", "Magura", "মাগুরা", "div_khulna", "Khulna"),
                StaticDistrict("dist_meherpur", "Meherpur", "মেহেরপুর", "div_khulna", "Khulna"),
                StaticDistrict("dist_narail", "Narail", "নড়াইল", "div_khulna", "Khulna"),
            ),
        ),
        StaticDivision(
            id = "div_barishal",
            nameEn = "Barishal",
            nameBn = "বরিশাল",
            districts = listOf(
                StaticDistrict("dist_barishal", "Barishal", "বরিশাল", "div_barishal", "Barishal", listOf(
                    StaticPlace("Barishal Sadar", "বরিশাল সদর"),
                    StaticPlace("Babuganj", "বাবুগঞ্জ"),
                )),
                StaticDistrict("dist_bhola", "Bhola", "ভোলা", "div_barishal", "Barishal"),
                StaticDistrict("dist_patuakhali", "Patuakhali", "পটুয়াখালী", "div_barishal", "Barishal", listOf(
                    StaticPlace("Patuakhali Sadar", "পটুয়াখালী সদর"),
                    StaticPlace("Kuakata", "কুয়াকাটা"),
                )),
                StaticDistrict("dist_pirojpur", "Pirojpur", "পিরোজপুর", "div_barishal", "Barishal"),
                StaticDistrict("dist_jhalokati", "Jhalokati", "ঝালকাঠি", "div_barishal", "Barishal"),
                StaticDistrict("dist_barguna", "Barguna", "বরগুনা", "div_barishal", "Barishal"),
            ),
        ),
        StaticDivision(
            id = "div_sylhet",
            nameEn = "Sylhet",
            nameBn = "সিলেট",
            districts = listOf(
                StaticDistrict("dist_sylhet", "Sylhet", "সিলেট", "div_sylhet", "Sylhet", listOf(
                    StaticPlace("Sylhet Sadar", "সিলেট সদর"),
                    StaticPlace("Beanibazar", "বিয়ানীবাজার"),
                    StaticPlace("Gowainghat", "গোয়াইনঘাট"),
                )),
                StaticDistrict("dist_moulvibazar", "Moulvibazar", "মৌলভীবাজার", "div_sylhet", "Sylhet", listOf(
                    StaticPlace("Moulvibazar Sadar", "মৌলভীবাজার সদর"),
                    StaticPlace("Sreemangal", "শ্রীমঙ্গল"),
                )),
                StaticDistrict("dist_habiganj", "Habiganj", "হবিগঞ্জ", "div_sylhet", "Sylhet"),
                StaticDistrict("dist_sunamganj", "Sunamganj", "সুনামগঞ্জ", "div_sylhet", "Sylhet"),
            ),
        ),
        StaticDivision(
            id = "div_rangpur",
            nameEn = "Rangpur",
            nameBn = "রংপুর",
            districts = listOf(
                StaticDistrict("dist_rangpur", "Rangpur", "রংপুর", "div_rangpur", "Rangpur", listOf(
                    StaticPlace("Rangpur Sadar", "রংপুর সদর"),
                    StaticPlace("Mithapukur", "মিঠাপুকুর"),
                )),
                StaticDistrict("dist_dinajpur", "Dinajpur", "দিনাজপুর", "div_rangpur", "Rangpur"),
                StaticDistrict("dist_gaibandha", "Gaibandha", "গাইবান্ধা", "div_rangpur", "Rangpur"),
                StaticDistrict("dist_kurigram", "Kurigram", "কুড়িগ্রাম", "div_rangpur", "Rangpur"),
                StaticDistrict("dist_lalmonirhat", "Lalmonirhat", "লালমনিরহাট", "div_rangpur", "Rangpur"),
                StaticDistrict("dist_nilphamari", "Nilphamari", "নীলফামারী", "div_rangpur", "Rangpur", listOf(
                    StaticPlace("Nilphamari Sadar", "নীলফামারী সদর"),
                    StaticPlace("Saidpur", "সৈয়দপুর"),
                )),
                StaticDistrict("dist_panchagarh", "Panchagarh", "পঞ্চগড়", "div_rangpur", "Rangpur"),
                StaticDistrict("dist_thakurgaon", "Thakurgaon", "ঠাকুরগাঁও", "div_rangpur", "Rangpur"),
            ),
        ),
        StaticDivision(
            id = "div_mymensingh",
            nameEn = "Mymensingh",
            nameBn = "ময়মনসিংহ",
            districts = listOf(
                StaticDistrict("dist_mymensingh", "Mymensingh", "ময়মনসিংহ", "div_mymensingh", "Mymensingh", listOf(
                    StaticPlace("Mymensingh Sadar", "ময়মনসিংহ সদর"),
                    StaticPlace("Bhaluka", "ভালুকা"),
                    StaticPlace("Trishal", "ত্রিশাল"),
                )),
                StaticDistrict("dist_jamalpur", "Jamalpur", "জামালপুর", "div_mymensingh", "Mymensingh"),
                StaticDistrict("dist_netrokona", "Netrokona", "নেত্রকোণা", "div_mymensingh", "Mymensingh"),
                StaticDistrict("dist_sherpur", "Sherpur", "শেরপুর", "div_mymensingh", "Mymensingh"),
            ),
        ),
    )

    val allDistricts: List<StaticDistrict> by lazy {
        divisions.flatMap { it.districts }
    }

    fun divisionForDistrict(districtName: String): StaticDivision =
        divisions.firstOrNull { div ->
            div.districts.any { it.nameEn.equals(districtName, ignoreCase = true) || it.nameBn == districtName }
        } ?: divisions.first()

    fun findDistrict(nameOrId: String): StaticDistrict? =
        allDistricts.firstOrNull {
            it.id == nameOrId || it.nameEn.equals(nameOrId, ignoreCase = true) || it.nameBn == nameOrId
        }

    fun labelForDivision(nameEn: String, isBangla: Boolean): String {
        val div = divisions.firstOrNull { it.nameEn.equals(nameEn, ignoreCase = true) } ?: return nameEn
        return if (isBangla) div.nameBn else div.nameEn
    }

    fun labelForDistrict(nameEn: String, isBangla: Boolean): String {
        val dist = findDistrict(nameEn) ?: return nameEn
        return if (isBangla) dist.nameBn else dist.nameEn
    }
}
