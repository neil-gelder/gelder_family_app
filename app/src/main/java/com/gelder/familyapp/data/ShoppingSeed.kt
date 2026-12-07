package com.gelder.familyapp.data

import androidx.compose.ui.graphics.Color
import com.gelder.familyapp.ui.theme.Blush
import com.gelder.familyapp.ui.theme.Butter
import com.gelder.familyapp.ui.theme.Coral
import com.gelder.familyapp.ui.theme.Lilac
import com.gelder.familyapp.ui.theme.Mint
import com.gelder.familyapp.ui.theme.Peach
import com.gelder.familyapp.ui.theme.Sage
import com.gelder.familyapp.ui.theme.Sky

/** A shopping list section with its own pastel colour and emoji. */
data class Section(val name: String, val emoji: String, val color: Color)

object Sections {
    val all: List<Section> = listOf(
        Section("Bakery", "🥖", Peach),
        Section("Dairy & Alternatives", "🥛", Sky),
        Section("Meat/Additional", "🍗", Coral),
        Section("Fruit & Vegetables", "🥕", Sage),
        Section("Drinks", "🧃", Mint),
        Section("Pantry & Cooking", "🫙", Butter),
        Section("Snacks & Treats", "🍪", Blush),
        Section("Personal Care", "🧴", Lilac),
        Section("Misc", "🔋", Color(0xFFE6E1EA)),
    )

    fun byName(name: String): Section = all.firstOrNull { it.name == name } ?: all.last()
}

/** Starting items for the shared shopping list, from Neil's list. */
object ShoppingSeed {
    val items: Map<String, List<String>> = linkedMapOf(
        "Bakery" to listOf("Bread", "Crust bread", "Burger bread", "Wraps", "Doughnuts"),
        "Dairy & Alternatives" to listOf(
            "Oat milk", "Oat milk (barista)", "Cows milk", "BBQ cheese", "Eggs",
            "Greek yogurt", "Butter", "Halloumi burger", "Cheese",
        ),
        "Meat/Additional" to listOf(
            "Bacon", "Burgers", "250g mince", "Noodles", "Chicken", "Chicken breast",
            "Chicken wings", "Chicken thighs", "Chips", "Pie", "Pie veggie",
        ),
        "Fruit & Vegetables" to listOf(
            "Banana", "Strawberry", "Potatoes", "Little potatoes", "Cauliflower", "Leek",
            "Red onion", "Salad", "Corn", "Lemon", "Aubergine 🍆",
        ),
        "Drinks" to listOf("Apple Juice", "Coffee", "Tea Bags", "Prosecco"),
        "Pantry & Cooking" to listOf("Pesto", "Broth mix", "Sugar", "Pie", "Noodles"),
        "Snacks & Treats" to listOf("Treats", "Chocolate bag", "Tik too", "Cookies", "Sweets", "Popcorn"),
        "Personal Care" to listOf(
            "Deodorant", "Dove Soap", "Lippy thing", "Paracetamol", "Ibuprofen",
            "Antiacids", "Nexium", "Moisturiser",
        ),
        "Misc" to listOf("Card Noah", "Batteries", "Mixed spice"),
    )
}
