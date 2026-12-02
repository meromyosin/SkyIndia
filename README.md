# SkyIndia - Indian Flight Price Comparison App

An Android app (Kotlin + Jetpack Compose + Material 3) that compares domestic flight prices across major Indian travel apps:
- **MakeMyTrip**
- **Goibibo**
- **Cleartrip**
- **ixigo**
- **EaseMyTrip**
- **Yatra**

## Features
- Search flights between major Indian airports (`DEL`, `BOM`, `BLR`, `MAA`, `HYD`, `CCU`, `GOI`, `PNQ`, `AMD`, `COK`) with quick swap and popular route chips.
- Side-by-side price comparison per flight with **Best Price** badge and bank/UPI offer highlights.
- Sort by **Cheapest**, **Fastest**, or **Earliest**, and filter by **Non-stop only**.
- Tap any provider row to open the booking app/website.

## Building
1. Open `/data/data/com.termux/files/home/SkyIndia` in **Android Studio** (or run `./gradlew assembleDebug` in an environment with Android SDK & JDK 17).
2. To connect live fares, replace the fare generator in `FlightRepository.kt` with your preferred flight aggregator API (e.g., Amadeus, Skyscanner, or Travelpayouts).
