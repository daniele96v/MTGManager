package com.mtgmanager.core.network

object NetworkConfig {
    const val USER_AGENT = "MTGManager/0.2.0 (KMP; Offline-First MTG Collection Manager)"
    const val ACCEPT_JSON = "application/json;q=0.9,*/*;q=0.8"

    const val SCRYFALL_BULK_DATA_URL = "https://api.scryfall.com/bulk-data"
    const val SCRYFALL_SETS_URL = "https://api.scryfall.com/sets"

    const val MTGJSON_META_URL = "https://mtgjson.com/api/v5/Meta.json"
    const val MTGJSON_IDENTIFIERS_CSV_GZ_URL = "https://mtgjson.com/api/v5/csv/cardIdentifiers.csv.gz"
    const val MTGJSON_ALL_PRICES_TODAY_GZ_URL = "https://mtgjson.com/api/v5/AllPricesToday.json.gz"

    const val FRANKFURTER_EUR_USD_URL = "https://api.frankfurter.dev/v1/latest?base=EUR&symbols=USD"
}
