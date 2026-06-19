package com.pricewise.internet

import org.springframework.boot.ApplicationRunner
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

@Configuration
class BroadbandSeeder {

    // Manually maintained ISP packages. Admin updates these via the API
    // (see InternetController), or edit here and restart.
    // NOTE: prices/speeds below are PLACEHOLDERS — replace with real values.
    private val seedData = listOf(
        // ---- Nayatel ----
        Triple("Nayatel", "Home Unlimited 20 Mbps", 1700.0) to "20 Mbps",
        Triple("Nayatel", "Home Unlimited 30 Mbps", 2150.0) to "30 Mbps",
        Triple("Nayatel", "Home Unlimited 40 Mbps", 3350.0) to "40 Mbps",
        Triple("Nayatel", "Home Unlimited 50 Mbps", 4100.0) to "50 Mbps",
        Triple("Nayatel", "Home Unlimited 70 Mbps", 5000.0) to "70 Mbps",
        Triple("Nayatel", "Home Unlimited 100 Mbps",6900.0) to "100 Mbps",
        Triple("Nayatel", "Home Unlimited 200 Mbps",13500.0) to "200 Mbps",
        Triple("Nayatel", "Home Unlimited 350 Mbps",23000.0) to "350 Mbps",
        // ---- PTCL ----
        Triple("PTCL", "Flash Fiber 10 Mbps", 2999.0) to "10 Mbps",
        Triple("PTCL", "Flash Fiber 20 Mbps", 3299.0) to "20 Mbps",
        Triple("PTCL", "Flash Fiber 30 Mbps", 3999.0) to "30 Mbps",
        Triple("PTCL", "Flash Fiber 50 Mbps", 6299.0) to "50 Mbps",
        Triple("PTCL", "Flash Fiber 100 Mbps",10999.0) to "100 Mbps",
        // ---- StormFiber ----
        Triple("StormFiber", "ICE 2 Mbps", 1699.0) to "2 Mbps",
        Triple("StormFiber", "Cyclone 6Mbps", 1999.0) to "6 Mbps",
        Triple("StormFiber", "Typhoon 25 Mbps", 2414.0) to "25 Mbps",
        Triple("StormFiber", "Blizzard 40 Mbps", 3649.0) to "40 Mbps",
        Triple("StormFiber", "Thunder 50 Mbps", 4849.0) to "50 Mbps",
        Triple("StormFiber", "Tornado 70 Mbps", 5899.0) to "70 Mbps",
        Triple("StormFiber", "Hurricane 115 Mbps", 7399.0) to "115 Mbps",
        Triple("StormFiber", "Blitz 200 Mbps", 12299.0) to "200 Mbps",
        Triple("StormFiber", "Storm Surge 275 Mbps", 15399.0) to "275 Mbps"
    )

    @Bean
    fun seedBroadband(repo: InternetRepository) = ApplicationRunner {
        // Only seed if no broadband rows exist yet (so we don't duplicate on every restart).
        if (repo.findByType("BROADBAND").isEmpty()) {
            val rows = seedData.map { (info, speed) ->
                val (provider, name, price) = info
                InternetPackage(
                    provider = provider,
                    type = "BROADBAND",
                    packageName = name,
                    price = price,
                    speedOrData = speed
                )
            }
            repo.saveAll(rows)
        }
    }
}