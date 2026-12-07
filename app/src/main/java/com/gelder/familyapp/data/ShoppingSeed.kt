package com.gelder.familyapp.data

/** Starting sections and items for the shared shopping list, from Neil's list. */
object ShoppingSeed {
    val sections: List<Pair<String, List<String>>> = listOf(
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
            "Red onion", "Salad", "Corn", "Lemon", "Aubergine",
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
