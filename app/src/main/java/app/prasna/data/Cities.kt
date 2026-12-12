package app.prasna.data

import app.prasna.core.Place
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/** Built-in cities (work offline) plus online search through Open-Meteo's free geocoding API. */
object Cities {
    private const val MY = "Asia/Kuala_Lumpur"
    private const val IN = "Asia/Kolkata"

    val DEFAULT = Place("Kuala Lumpur, Malaysia", 3.1390, 101.6869, MY)

    val BUILT_IN: List<Place> = listOf(
        DEFAULT,
        Place("Petaling Jaya, Selangor", 3.1073, 101.6067, MY),
        Place("Shah Alam, Selangor", 3.0733, 101.5185, MY),
        Place("Klang, Selangor", 3.0449, 101.4456, MY),
        Place("Kajang, Selangor", 2.9935, 101.7871, MY),
        Place("Seremban, Negeri Sembilan", 2.7259, 101.9424, MY),
        Place("Melaka, Malaysia", 2.1896, 102.2501, MY),
        Place("Johor Bahru, Johor", 1.4927, 103.7414, MY),
        Place("Batu Pahat, Johor", 1.8548, 102.9325, MY),
        Place("Ipoh, Perak", 4.5975, 101.0901, MY),
        Place("Taiping, Perak", 4.8500, 100.7333, MY),
        Place("Teluk Intan, Perak", 4.0259, 101.0213, MY),
        Place("George Town, Penang", 5.4141, 100.3288, MY),
        Place("Butterworth, Penang", 5.3991, 100.3638, MY),
        Place("Sungai Petani, Kedah", 5.6470, 100.4877, MY),
        Place("Alor Setar, Kedah", 6.1248, 100.3678, MY),
        Place("Kangar, Perlis", 6.4414, 100.1986, MY),
        Place("Kuantan, Pahang", 3.8077, 103.3260, MY),
        Place("Kuala Terengganu, Terengganu", 5.3296, 103.1370, MY),
        Place("Kota Bharu, Kelantan", 6.1254, 102.2381, MY),
        Place("Kuching, Sarawak", 1.5535, 110.3593, MY),
        Place("Miri, Sarawak", 4.3995, 113.9914, MY),
        Place("Kota Kinabalu, Sabah", 5.9804, 116.0735, MY),
        Place("Sandakan, Sabah", 5.8402, 118.1179, MY),
        Place("Singapore", 1.3521, 103.8198, "Asia/Singapore"),
        Place("Chennai, Tamil Nadu", 13.0827, 80.2707, IN),
        Place("Madurai, Tamil Nadu", 9.9252, 78.1198, IN),
        Place("Tiruchirappalli, Tamil Nadu", 10.7905, 78.7047, IN),
        Place("Thanjavur, Tamil Nadu", 10.7870, 79.1378, IN),
        Place("Kumbakonam, Tamil Nadu", 10.9617, 79.3881, IN),
        Place("Vaitheeswaran Koil, Tamil Nadu", 11.1955, 79.7116, IN),
        Place("Coimbatore, Tamil Nadu", 11.0168, 76.9558, IN),
        Place("Salem, Tamil Nadu", 11.6643, 78.1460, IN),
        Place("Tirunelveli, Tamil Nadu", 8.7139, 77.7567, IN),
        Place("Puducherry", 11.9416, 79.8083, IN),
        Place("Thiruvananthapuram, Kerala", 8.5241, 76.9366, IN),
        Place("Kochi, Kerala", 9.9312, 76.2673, IN),
        Place("Thrissur, Kerala", 10.5276, 76.2144, IN),
        Place("Kozhikode, Kerala", 11.2588, 75.7804, IN),
        Place("Bengaluru, Karnataka", 12.9716, 77.5946, IN),
        Place("Mysuru, Karnataka", 12.2958, 76.6394, IN),
        Place("Hyderabad, Telangana", 17.3850, 78.4867, IN),
        Place("Mumbai, Maharashtra", 19.0760, 72.8777, IN),
        Place("New Delhi", 28.6139, 77.2090, IN),
        Place("Kolkata, West Bengal", 22.5726, 88.3639, IN),
        Place("Ujjain, Madhya Pradesh", 23.1765, 75.7885, IN),
        Place("Varanasi, Uttar Pradesh", 25.3176, 82.9739, IN),
        Place("Colombo, Sri Lanka", 6.9271, 79.8612, "Asia/Colombo"),
        Place("Jaffna, Sri Lanka", 9.6615, 80.0255, "Asia/Colombo"),
    )

    fun searchOffline(q: String): List<Place> {
        val t = q.trim().lowercase()
        if (t.isEmpty()) return emptyList()
        return BUILT_IN.filter { it.name.lowercase().contains(t) }
    }

    /** Open-Meteo geocoding: returns name, coordinates and IANA time zone. */
    fun searchOnline(q: String): List<Place> {
        val url = "https://geocoding-api.open-meteo.com/v1/search?count=10&language=en&format=json&name=" + URLEncoder.encode(q.trim(), "UTF-8")
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.connectTimeout = 10_000
        conn.readTimeout = 15_000
        val text = conn.inputStream.bufferedReader().use { it.readText() }
        val arr = JSONObject(text).optJSONArray("results") ?: return emptyList()
        return (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            val name = listOf(o.optString("name"), o.optString("admin1"), o.optString("country"))
                .filter { it.isNotBlank() }.distinct().joinToString(", ")
            Place(name, o.getDouble("latitude"), o.getDouble("longitude"), o.optString("timezone").ifBlank { "UTC" })
        }
    }
}
