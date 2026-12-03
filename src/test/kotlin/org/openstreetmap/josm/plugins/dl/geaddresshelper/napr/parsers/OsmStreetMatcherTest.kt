package org.openstreetmap.josm.plugins.dl.geaddresshelper.napr.parsers

import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.openstreetmap.josm.plugins.dl.geaddresshelper.napr.matching.Matcher
import org.openstreetmap.josm.plugins.dl.geaddresshelper.napr.matching.StreetNameMatcher

class OsmStreetMatcherTest {
    @Test
    fun checkMatch() {
        val raw1 = "აქვსენტი ცაგარელის ქუჩა"
        val raw2 = "ქუჩა ა. ცაგარელი"
        val result = Matcher(raw1, raw2).match()

        assertNotNull(result)
    }

    @Test
    @DisplayName("одинаковые имена и разные фамилии")
    fun bestOrNull_1() {
        val street1 = "შალვა ნუცუბიძის ქუჩა"
        val street2 = "შალვა ამირანაშვილის ქუჩა"
        val raw = " შალვა ნუცუბიძის ქუჩა"
        val result = StreetNameMatcher.bestLongerMatchedOrNull(listOf(street1, street2), query = raw)

        assertEquals(result, street1)
    }

    @Test
    @DisplayName("одинаковые имена и разные фамилии, кандидат без имени")
    fun bestOrNull_2() {
        val street1 = "შალვა ნუცუბიძის ქუჩა"
        val street2 = "შალვა ამირანაშვილის ქუჩა"
        val raw = "ნუცუბიძის ქუჩა"
        val result = StreetNameMatcher.bestLongerMatchedOrNull(listOf(street1, street2), query = raw)

        assertEquals(result, street1)
    }

    @Test
    @DisplayName("одинаковые имена и разные фамилии, кандидат с сокращением")
    fun bestOrNull_3() {
        val street1 = "შალვა ნუცუბიძის ქუჩა"
        val street2 = "შალვა ამირანაშვილის ქუჩა"
        val raw = "შ ნუცუბიძის ქუჩა"
        val result = StreetNameMatcher.bestLongerMatchedOrNull(listOf(street1, street2), query = raw)

        assertEquals(street1, result)
    }

    @Test
    @DisplayName("улицы в цифрами должны полностью совпадать")
    fun matchNumeral() {
        val street1 = "მე-4 ქუჩის IV ჩიხი"
        val street2 = "მე-4 ქუჩის VI ჩიხი"
        val match = Matcher(street1, street2).match().isMatched()

        assertEquals(false, match)
    }

    @Test
    @DisplayName("улицы в цифрами должны полностью совпадать")
    fun matchNumeral2() {
        val street1 = "მე-4 ქუჩის IV ჩიხი"
        val street2 = "მე-4 ქუჩის VI ჩიხი"
        val match = Matcher(street2, street1).match().isMatched()

        assertEquals(false, match)
    }

    @Test
    @DisplayName("улица и переулок не должен совпадать")
    fun matchNumeral3() {
        val street1 = "ზურაბ ნაფეტვარიძის შესახვევი"
        val street2 = "ზურაბ ნაფეტვარიძის ქუჩა"
        val match = Matcher(street2, street1).match().isMatched()

        assertEquals(false, match)
    }

   @Test
    @DisplayName("2 слова, одно отличатся на 1 букву")
    fun matchNumeral5() {
        val street1 = "გურიის ქუჩა"
        val street2 = "გურიას ქუჩა"
        val match = Matcher(street1, street2).match().isMatched()

        assertEquals(true, match)
    }

    @Test
    @DisplayName("одинаковые имена и разные фамилии")
    fun matchNumeral6() {
        val street1 = "დავით აღმაშენებლის ქუჩა"
        val street2 = "დავით ლოლუას ქუჩა"
        val match = Matcher(street1, street2).match().isMatched()

        assertEquals(false, match)
    }

    @Test
    @DisplayName("одинаковые имена и разные фамилии, кандидат с сокращением")
    fun m_1() {
        val street1 = "შალვა ნუცუბიძის ქუჩა"
        val raw = "შ ნუცუბიძის ქუჩა"
        val match1 = Matcher(street1, raw).match().isMatched()

        assertEquals(true, match1)
    }

    @Test
    @DisplayName("фамили и имя плюс фамилия")
    fun b_2() {
        val street1 = "შალვა ნუცუბიძის ქუჩა"
        val raw = "ნუცუბიძის ქუჩა"
        val match1 = Matcher(street1, raw).match().isMatched()

        assertEquals(true, match1)
    }

    @Test
    @DisplayName("")
    fun b_22() {
        val street1 = "ვახტანგ გორგასალის ქუჩა"
        val street2 = "ვახტანგ გორგასლის ქუჩა"
        val match1 = Matcher(street1, street2).match().isMatched()

        assertEquals(true, match1)
    }

}