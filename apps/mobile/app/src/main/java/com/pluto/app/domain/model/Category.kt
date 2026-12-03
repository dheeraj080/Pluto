package com.pluto.app.domain.model

/**
 * Represents an expense category.
 *
 * Designed to be extensible for custom categories while offering universal
 * multi-currency defaults.
 */
data class Category(
  val id: String,
  val name: String,
  val iconName: String,
  val colorHex: String,
  val isCustom: Boolean = false
) {
  companion object {
    val FOOD = Category("food", "Food & Dining", "Restaurant", "#FF6B6B")
    val GROCERIES = Category("groceries", "Groceries", "ShoppingCart", "#4ECDC4")
    val TRANSPORT = Category("transport", "Transport", "DirectionsSubway", "#45B7D1")
    val ACCOMMODATION = Category("accommodation", "Accommodation", "Home", "#96CEB4")
    val SHOPPING = Category("shopping", "Shopping", "ShoppingBag", "#FFEEAD")
    val ENTERTAINMENT = Category("entertainment", "Entertainment", "Movie", "#D4A5A5")
    val EDUCATION = Category("education", "Education & Courses", "School", "#9B59B6")
    val HEALTH = Category("health", "Health & Medical", "LocalHospital", "#E74C3C")
    val BILLS = Category("bills", "Bills & Utilities", "ReceiptLong", "#34495E")
    val FEES_ADMIN = Category("fees_admin", "Fees & Admin", "Badge", "#7F8C8D")
    val TRAVEL = Category("travel", "Travel & Transit", "Flight", "#3498DB")
    val OTHER = Category("other", "Other", "Category", "#95A5A6")

    val DEFAULT_CATEGORIES: List<Category> = listOf(
      FOOD,
      GROCERIES,
      TRANSPORT,
      ACCOMMODATION,
      SHOPPING,
      ENTERTAINMENT,
      EDUCATION,
      HEALTH,
      BILLS,
      FEES_ADMIN,
      TRAVEL,
      OTHER
    )

    fun findById(id: String): Category = when (id) {
      "tuition", "books_supplies" -> EDUCATION
      "dorm_rent" -> ACCOMMODATION
      "campus_dining" -> FOOD
      "visa_immigration" -> FEES_ADMIN
      else -> DEFAULT_CATEGORIES.find { it.id == id } ?: OTHER
    }
  }
}
