package com.example.domain

enum class Carrier(val id: String) {
  JAZZ("JAZZ"),
  ZONG("ZONG"),
  UFONE("UFONE"),
  TELENOR("TELENOR"),
  SCOM("SCOM"),
  UNKNOWN("UNKNOWN");

  companion object {
    fun fromId(id: String): Carrier = entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: UNKNOWN
  }
}
