package app.tuckd.data.model

object WardrobeDefaults {

    val ITEM_TYPES = listOf(
        "Рубашка", "Футболка", "Поло", "Свитер", "Джемпер", "Толстовка", "Худи",
        "Платье", "Сарафан", "Юбка", "Блузка",
        "Брюки", "Джинсы", "Шорты", "Леггинсы",
        "Пальто", "Куртка", "Пуховик", "Пиджак", "Жакет", "Жилет",
        "Кроссовки", "Туфли", "Ботинки", "Сапоги", "Сандалии", "Шлёпанцы",
        "Носки", "Колготки", "Нижнее бельё",
        "Шапка", "Шарф", "Перчатки", "Ремень", "Галстук",
        "Купальник", "Спортивный костюм",
        "Домашняя одежда", "Пижама"
    )

    val CLOTHING_LETTER_SIZES = listOf("XS", "S", "M", "L", "XL", "XXL", "XXXL")

    val CLOTHING_NUMBER_SIZES = listOf(
        "40", "42", "44", "46", "48", "50", "52", "54", "56", "58", "60"
    )

    val SHOE_SIZES_EU = listOf(
        "20", "21", "22", "23", "24", "25", "26", "27", "28", "29", "30",
        "31", "32", "33", "34", "35", "36", "37", "38", "39",
        "40", "41", "42", "43", "44", "45", "46", "47", "48"
    )

    val SEASON_TAGS = listOf("Зима", "Лето", "Весна", "Осень", "Всесезонное")

    val OCCASION_TAGS = listOf(
        "Офис", "Спорт", "Праздник", "Casual", "Вечеринка", "Дом",
        "Пляж", "Туризм", "Свидание", "Деловое"
    )

    val ALL_TAGS get() = SEASON_TAGS + OCCASION_TAGS

    val SUGGESTED_LOCATIONS = listOf(
        "Шкаф A1", "Шкаф A2", "Шкаф A3", "Шкаф A4",
        "Балкон Б1", "Балкон Б2",
        "Кладовая", "Сезонное хранение",
        "Гардероб", "Прихожая"
    )

    val WARDROBE_ICONS = listOf(
        "👗", "👔", "👕", "👖", "🧥", "🧦", "👟", "👠", "🏠", "🧺", "📦", "🎒"
    )

    private val SHOE_TYPES = setOf(
        "Кроссовки", "Туфли", "Ботинки", "Сапоги", "Сандалии", "Шлёпанцы"
    )

    private val CHILD_CLOTHING = setOf(
        "Детская одежда", "Детская куртка"
    )

    fun getSuggestedSizes(itemType: String): List<String> = when {
        SHOE_TYPES.any { itemType.contains(it, ignoreCase = true) } -> SHOE_SIZES_EU
        else -> CLOTHING_LETTER_SIZES + CLOTHING_NUMBER_SIZES
    }
}
