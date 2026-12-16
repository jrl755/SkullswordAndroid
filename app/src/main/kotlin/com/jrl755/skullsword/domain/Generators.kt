package com.jrl755.skullsword.domain

import kotlin.random.Random

/**
 * Adventure-text generators ported from
 * `/Users/jrl755/Documents/Development/Python/AdventureMakerPlus2/AdventureMakerPlus2.py`.
 *
 * Each generator takes the lore inventory and a [Random] instance.
 * Band weights are passed verbatim to [weightedChoice]; the two
 * formerly-buggy bands from the Python reference (createLocation
 * tail, createSite tail) are now contiguous-by-construction here.
 *
 * RNG semantics: Kotlin's [Random] and Python's [random] do NOT
 * produce identical sequences from the same seed (different
 * algorithms). Tests assert band proportions, not exact strings.
 */

/** Python-style str.title(): lowercase then capitalize first letter of each space-separated word. */
private fun String.pythonTitle(): String =
    split(" ").joinToString(" ") { word ->
        if (word.isEmpty()) word
        else word.lowercase().replaceFirstChar(Char::uppercaseChar)
    }

private fun List<String>.pickTitled(rng: Random): String = random(rng).trim().pythonTitle()
private fun List<String>.pickTrimmed(rng: Random): String = random(rng).trim()

private fun String.looksPlural(): Boolean {
    val lower = lowercase()
    return lower.endsWith("s") &&
        !lower.endsWith("ss") &&
        !lower.endsWith("is") &&
        !lower.endsWith("us")
}

data class SiteOutput(val final: String, val inClause: String)

fun createCreature(rng: Random, lore: Lore, base: String = ""): String {
    val descriptor = lore.getValue("creature_descriptor_list").pickTitled(rng)
    val tail = lore.getValue("creature_tail_list").pickTitled(rng)
    val cleanBase = base.trim()
    val type = if (cleanBase.isEmpty())
        lore.getValue("creature_type_list").pickTitled(rng)
    else cleanBase.pythonTitle()
    return "The $descriptor $type of $tail"
}

fun createSetup(rng: Random, lore: Lore, localPerson: String): String {
    val howMet = lore.getValue("how_met_list").pickTrimmed(rng)
    val howTravel = lore.getValue("how_travel_list").pickTrimmed(rng)
    val howTell = lore.getValue("how_tell_list").pickTrimmed(rng)
    val dayDescription = lore.getValue("day_desc_list").pickTrimmed(rng)
    val dayTime = lore.getValue("time_list").pickTrimmed(rng)
    val personDescription = lore.getValue("person_desc_list").pickTrimmed(rng)
    val meeting = lore.getValue("meeting_list").pickTrimmed(rng)
    val proximity = lore.getValue("proximity_list").pickTrimmed(rng)
    val travelTime = if (rng.weightedChoice(listOf(50 to "days", 50 to "weeks")) == "days") {
        val days = rng.nextInt(5, 29)  // Python randint(5, 28) is inclusive both ends
        "$days days"
    } else {
        val weeks = rng.nextInt(2, 6)  // Python randint(2, 5)
        "$weeks weeks"
    }
    val direction = lore.getValue("direction_list").pickTrimmed(rng)
    return "On $dayDescription $dayTime you $howMet $personDescription $localPerson $meeting. " +
        "The $localPerson $howTell that $travelTime $howTravel to the $direction, $proximity "
}

fun createLocation(rng: Random, lore: Lore, base: String = ""): String {
    val cleanBase = base.trim()
    val locationMain = if (cleanBase.isEmpty())
        lore.getValue("geography_list").pickTitled(rng)
    else cleanBase.pythonTitle()

    val tailKind = rng.weightedChoice(listOf(
        5 to "none",
        35 to "of",
        30 to "of_the",
        30 to "of_the_descriptor",
    ))
    val locationTail = when (tailKind) {
        "none" -> ""
        "of" -> "of " + lore.getValue("of_list").pickTitled(rng)
        "of_the" -> "of the " + lore.getValue("geo_of_the_list").pickTitled(rng)
        else -> "of the " +
            lore.getValue("descriptor_list").pickTitled(rng) + " " +
            lore.getValue("geo_of_the_list").pickTitled(rng)
    }

    val locationHead = if (rng.weightedChoice(listOf(25 to "plain", 75 to "with_descriptor")) == "plain")
        locationMain
    else
        lore.getValue("geo_descriptor_list").pickTitled(rng) + " " + locationMain

    return if (locationTail.isEmpty()) "The $locationHead" else "The $locationHead $locationTail"
}

fun createSite(rng: Random, lore: Lore, base: String = ""): SiteOutput {
    val cleanBase = base.trim()
    val siteMain = if (cleanBase.isEmpty())
        lore.getValue("location_list").pickTitled(rng)
    else cleanBase.pythonTitle()

    val inClause = if (siteMain.looksPlural()) "in those $siteMain" else "in that $siteMain"

    val tailKind = rng.weightedChoice(listOf(
        10 to "none",
        20 to "of",
        30 to "of_the",
        10 to "of_the_person_desc",
        30 to "of_the_descriptor",
    ))
    val siteTail = when (tailKind) {
        "none" -> ""
        "of" -> "of " + lore.getValue("of_list").pickTitled(rng)
        "of_the" -> "of the " + lore.getValue("of_the_list").pickTitled(rng)
        "of_the_person_desc" -> "of the " +
            lore.getValue("person_desc_list2").pickTitled(rng) + " " +
            lore.getValue("of_the_list").pickTitled(rng)
        else -> "of the " +
            lore.getValue("descriptor_list").pickTitled(rng) + " " +
            lore.getValue("of_the_list").pickTitled(rng)
    }

    val headPlain = rng.weightedChoice(listOf(20 to "plain", 80 to "with_descriptor")) == "plain"
    val siteHead = if (headPlain && siteTail.isNotEmpty())
        siteMain
    else
        lore.getValue("descriptor_list").pickTitled(rng) + " " + siteMain

    val finalText = if (siteTail.isEmpty()) "The $siteHead" else "The $siteHead $siteTail"
    return SiteOutput(finalText, inClause)
}

fun createItem(rng: Random, lore: Lore, base: String = "", materialChoice: Int = 0): String {
    val cleanBase = base.trim()
    val itemMain: String
    val itemMaterial: String
    if (cleanBase.isEmpty()) {
        if (rng.weightedChoice(listOf(68 to "hard", 32 to "soft")) == "hard") {
            itemMain = lore.getValue("hard_item_list").pickTitled(rng)
            itemMaterial = lore.getValue("hard_material_list").pickTitled(rng)
        } else {
            itemMain = lore.getValue("soft_item_list").pickTitled(rng)
            itemMaterial = lore.getValue("soft_material_list").pickTitled(rng)
        }
    } else {
        itemMain = cleanBase.pythonTitle()
        itemMaterial = when (materialChoice) {
            1 -> lore.getValue("hard_material_list").pickTitled(rng)
            2 -> lore.getValue("soft_material_list").pickTitled(rng)
            else -> if (rng.weightedChoice(listOf(68 to "hard", 32 to "soft")) == "hard") {
                lore.getValue("hard_material_list").pickTitled(rng)
            } else {
                lore.getValue("soft_material_list").pickTitled(rng)
            }
        }
    }

    val headKind = rng.weightedChoice(listOf(
        25 to "material",
        50 to "descriptor_material",
        25 to "descriptor_only",
    ))
    val itemHead: String
    var itemTail = ""
    when (headKind) {
        "material" -> itemHead = itemMaterial
        "descriptor_material" -> itemHead = lore.getValue("descriptor_list").pickTitled(rng) + " " + itemMaterial
        else -> {
            itemHead = lore.getValue("descriptor_list").pickTitled(rng)
            itemTail = when (rng.weightedChoice(listOf(
                5 to "none",
                45 to "of",
                25 to "of_the",
                25 to "of_the_descriptor",
            ))) {
                "none" -> ""
                "of" -> " of " + lore.getValue("of_item_list").pickTitled(rng)
                "of_the" -> " of the " + lore.getValue("of_the_list").pickTitled(rng)
                else -> " of the " +
                    lore.getValue("descriptor_list").pickTitled(rng) + " " +
                    lore.getValue("of_the_list").pickTitled(rng)
            }
        }
    }

    return "The $itemHead $itemMain$itemTail"
}

fun createAdventure(rng: Random, lore: Lore): String {
    val newPerson = lore.getValue("person_list").pickTrimmed(rng).lowercase()
    val newSetup = createSetup(rng, lore, newPerson)
    val newLocation = createLocation(rng, lore)
    val newSitePlacement = lore.getValue("placement_list").pickTrimmed(rng)
    val site = createSite(rng, lore)
    val beliefList = lore.getValue("belief_list")
    val newItemBelief = beliefList.pickTrimmed(rng)
    val itemBeliefSentence = newItemBelief.replaceFirstChar(Char::uppercaseChar)
    val newItemPlacement = site.inClause + " " + lore.getValue("placement_list2").pickTrimmed(rng)
    val newItem = createItem(rng, lore)
    val newWarning = lore.getValue("warning_list").pickTrimmed(rng)
    val distinctCreatureBeliefs = beliefList.filterNot {
        it.trim().equals(newItemBelief, ignoreCase = true)
    }
    val newCreatureBelief = if (distinctCreatureBeliefs.isNotEmpty()) {
        distinctCreatureBeliefs.pickTrimmed(rng)
    } else {
        beliefList.pickTrimmed(rng)
    }
    val newCreature = createCreature(rng, lore)
    val newDwelling = lore.getValue("dwelling_list").pickTrimmed(rng)
    return "$newSetup$newLocation $newSitePlacement ${site.final}. " +
        "$itemBeliefSentence that $newItemPlacement $newItem. " +
        "But beware, for the $newPerson $newWarning you that $newCreatureBelief that $newCreature $newDwelling!"
}
