package com.skyindia.flights.model

data class Airport(
    val code: String,
    val city: String,
    val name: String,
    val country: String = "India",
    val isInternational: Boolean = false
)

enum class BookingApp(
    val displayName: String,
    val accentHex: Long,
    val baseUrl: String,
    val priceBias: Int,
    val defaultOffer: String
) {
    // Major OTAs
    MAKEMYTRIP("MakeMyTrip", 0xFFE63946, "https://www.makemytrip.com/flights/", 40, "₹400 off HDFC"),
    GOIBIBO("Goibibo", 0xFFFF6B35, "https://www.goibibo.com/flights/", 0, "goCash ₹250"),
    EASEMYTRIP("EaseMyTrip", 0xFF118AB2, "https://www.easemytrip.com/flights.html", -80, "Zero Convenience Fee"),
    CLEARTRIP("Cleartrip", 0xFFF77F00, "https://www.cleartrip.com/flights", -50, "Flipkart Axis 5%"),
    YATRA("Yatra", 0xFFD62828, "https://www.yatra.com/flights", 60, "SBI Card 10% off"),
    IXIGO("ixigo", 0xFFEF476F, "https://www.ixigo.com/flights", -120, "₹300 off UPI"),
    IRCTC_AIR("IRCTC Air", 0xFF1D3557, "https://www.air.irctc.co.in/", -90, "Low Conv. Fee ₹59"),
    AKBAR("Akbar Travels", 0xFFB5179E, "https://www.akbartravels.com/flights", -20, "Zero Markup Deal"),
    VIA("Via.com", 0xFF0077B6, "https://in.via.com/flight-tickets", -10, "Instant ₹250 off"),
    SASTITICKET("SastiTicket", 0xFF2A9D8F, "https://www.sastiticket.com/", -100, "Budget Fare"),
    HAPPYEASYGO("HappyEasyGo", 0xFF2EC4B6, "https://www.happyeasygo.com/flight/", -110, "Instant ₹450 off"),
    MUSAFIR("Musafir.com", 0xFF457B9D, "https://in.musafir.com/", 20, "₹300 off Domestic"),
    THOMAS_COOK("Thomas Cook India", 0xFF023E8A, "https://www.thomascook.in/flights", 80, "Holiday Bundle"),
    SOTC("SOTC", 0xFFD90429, "https://www.sotc.in/flights", 75, "Special Fare"),
    RIYA_TRAVEL("Riya Travel", 0xFF3A0CA3, "https://www.riyatravel.com/", 10, "Agent Fare"),
    COX_AND_KINGS("Cox & Kings", 0xFF6A040F, "https://www.coxandkings.com/", 90, "Classic Fare"),
    CHEAPTICKET("CheapTicket.in", 0xFF0096C7, "https://www.cheapticket.in/", -95, "No Hidden Fee"),
    TRAVELGURU("TravelGuru", 0xFFFB8500, "https://www.travelguru.com/flights", 15, "₹200 off"),

    // Payment, Super-App & Bank Portals
    PAYTM("Paytm Travel", 0xFF00BAF2, "https://tickets.paytm.com/flights/", -40, "Flat ₹350 Cashback"),
    AMAZON_PAY("Amazon Pay Flights", 0xFFFF9900, "https://www.amazon.in/flights", 10, "Prime 5% Cashback"),
    FLIPKART("Flipkart Travel", 0xFF2874F0, "https://www.flipkart.com/travel/flights", -30, "SuperCoins 5% off"),
    PHONEPE("PhonePe Travel", 0xFF5F259F, "https://www.phonepe.com/", -25, "UPI ₹200 Cashback"),
    GOOGLE_PAY("Google Pay Travel", 0xFF4285F4, "https://pay.google.com/", -15, "Scratch Card Offer"),
    CRED_TRAVEL("CRED Travel", 0xFF1A1A1A, "https://cred.club/", 30, "CRED Coins 10%"),
    TATA_NEU("Tata Neu", 0xFF6B2D5C, "https://www.tataneu.com/", 5, "5% NeuCoins"),
    HDFC_SMARTBUY("HDFC SmartBuy", 0xFF004C8F, "https://offers.smartbuy.hdfcbank.com/", -70, "5X Reward Points"),
    ICICI_ISHOP("ICICI iShop", 0xFFF37021, "https://www.icicibank.com/", -45, "iShop 6X Rewards"),

    // Direct Airlines
    INDIGO("IndiGo", 0xFF001B94, "https://www.goindigo.in/", -60, "6E Rewards"),
    AIR_INDIA("Air India", 0xFFE31837, "https://www.airindia.com/", 20, "Maharaja Club"),
    AIR_INDIA_EXPRESS("Air India Express", 0xFFFF5722, "https://www.airindiaexpress.com/", -85, "Xpress Value"),
    AKASA_AIR("Akasa Air", 0xFFFF6600, "https://www.akasaair.com/", -75, "Zero Conv. on App"),
    SPICEJET("SpiceJet", 0xFFD9232A, "https://www.spicejet.com/", -55, "SpiceClub"),
    ALLIANCE_AIR("Alliance Air", 0xFF005EB8, "https://www.allianceair.in/", 35, "Regional Fare"),
    STAR_AIR("Star Air", 0xFF1B365D, "https://www.starair.in/", 45, "Regional Connect"),
    FLY91("Fly91", 0xFF00A896, "https://www.fly91.in/", -35, "Direct Fare"),
    INDIAONE_AIR("IndiaOne Air", 0xFF007F5F, "https://www.indiaoneair.com/", 25, "Regional Direct"),
    ZOOM_AIR("Zoom Air", 0xFF7209B7, "https://www.zoomair.in/", 30, "Direct Fare")
}

data class ProviderPrice(
    val app: BookingApp,
    val priceInr: Int,
    val offerText: String? = null,
    val deepLinkUrl: String
)

data class FlightOffer(
    val id: String,
    val airline: String,
    val flightNumber: String,
    val originCode: String,
    val destinationCode: String,
    val departureTime: String,
    val arrivalTime: String,
    val durationMinutes: Int,
    val stops: Int,
    val providerPrices: List<ProviderPrice>
) {
    val lowestPrice: ProviderPrice
        get() = providerPrices.minBy { it.priceInr }

    val formattedDuration: String
        get() {
            val h = durationMinutes / 60
            val m = durationMinutes % 60
            return "${h}h ${m}m"
        }

    val departureTimeAmPm: String
        get() = formatToAmPm(departureTime)

    val arrivalTimeAmPm: String
        get() = formatToAmPm(arrivalTime)
}

fun formatToAmPm(time24: String): String {
    val parts = time24.split(":")
    if (parts.size != 2) return time24
    val hour24 = parts[0].toIntOrNull() ?: return time24
    val min = parts[1].toIntOrNull() ?: return time24
    val period = if (hour24 < 12) "AM" else "PM"
    val hour12 = when {
        hour24 == 0 -> 12
        hour24 > 12 -> hour24 - 12
        else -> hour24
    }
    return String.format("%02d:%02d %s", hour12, min, period)
}

enum class SortOption(val label: String) {
    CHEAPEST("Cheapest"),
    FASTEST("Fastest"),
    EARLIEST("Earliest")
}

enum class CabinClass(val label: String, val multiplier: Double) {
    ECONOMY("Economy", 1.0),
    PREMIUM_ECONOMY("Prem. Economy", 1.45),
    BUSINESS("Business", 2.6)
}
