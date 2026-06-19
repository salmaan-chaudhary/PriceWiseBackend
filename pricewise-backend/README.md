# Pricewise Backend (Spring Boot + Kotlin + Maven)

Price comparison API with 4 modules: Products, Internet, Bus, Hotels.

## Run
1. Install MySQL, start it.
2. Set DB password (or it defaults to `root`):
   ```
   export DB_PASS=yourpassword
   ```
3. Run:
   ```
   mvn spring-boot:run
   ```
   DB `pricewise` is auto-created.

## Endpoints
- Products:  GET /api/products/search?q=iphone
- Internet:  GET /api/internet   |   /api/internet/mobile   |   /api/internet/broadband
- Bus:       GET /api/bus/search?from=lahore&to=islamabad
- Hotels:    GET /api/hotels/nearby?lat=31.5&lng=74.3&city=lahore

## IMPORTANT — before scrapers work
The CSS selectors in every *Scraper.kt are best-guess placeholders (marked // FIX selectors).
Open each target site, inspect the DOM, and correct the .select(...) / .selectFirst(...) strings.
That is the ONLY part that won't work out of the box.

## Adding more providers
- More platforms (Products): copy PriceOyeScraper.kt, change class name + URL + selectors.
- More networks/ISPs (Internet): copy JazzScraper.kt or NayatelScraper.kt.
- More bus operators: copy FaisalMoversScraper.kt.
Spring auto-injects every scraper into the matching Service via the List<...> constructor param.

## Nightly refresh
SchedulerConfig runs at 2 AM daily (cron 0 0 2 * * *).
