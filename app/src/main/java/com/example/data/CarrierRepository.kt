package com.example.data

import android.content.Context
import com.example.diagnostics.ErrorCause
import com.example.diagnostics.ErrorLogStore
import com.example.diagnostics.ErrorSeverity
import com.example.domain.Carrier
import com.example.domain.CarrierDetector
import org.json.JSONObject

class CarrierRepository(
  private val context: Context,
  private val errorLogStore: ErrorLogStore? = null,
) {
  // TODO verify against PTA numbering plan
  val prefixMap: Map<String, Carrier> by lazy {
    runCatching {
      val rawJson = context.assets.open(CARRIERS_ASSET_PATH).bufferedReader().use { it.readText() }
      buildPrefixMap(rawJson)
    }.getOrElse { throwable ->
      errorLogStore?.logNonFatal(
        severity = ErrorSeverity.ERROR,
        message = "Failed to load carrier prefix table",
        throwable = throwable,
        contextInfo = "CarrierRepository.prefixMap ($CARRIERS_ASSET_PATH)",
        explicitCause = ErrorCause.APP,
      )
      emptyMap()
    }
  }

  val detector: CarrierDetector by lazy { CarrierDetector(prefixMap) }

  companion object {
    const val CARRIERS_ASSET_PATH = "carriers.json"

    fun parseEntries(jsonString: String): List<Pair<String, Carrier>> {
      val root = JSONObject(jsonString)
      val carriersArray = root.getJSONArray("carriers")
      val entries = mutableListOf<Pair<String, Carrier>>()
      for (i in 0 until carriersArray.length()) {
        val obj = carriersArray.getJSONObject(i)
        val carrier = Carrier.fromId(obj.getString("id"))
        val prefixes = obj.getJSONArray("prefixes")
        for (j in 0 until prefixes.length()) {
          entries.add(prefixes.getString(j) to carrier)
        }
      }
      return entries
    }

    fun buildPrefixMap(jsonString: String): Map<String, Carrier> {
      val map = LinkedHashMap<String, Carrier>()
      for ((prefix, carrier) in parseEntries(jsonString)) {
        val existing = map[prefix]
        check(existing == null || existing == carrier) {
          "Duplicate carrier prefix '$prefix' mapped to both $existing and $carrier"
        }
        map[prefix] = carrier
      }
      return map
    }
  }
}
