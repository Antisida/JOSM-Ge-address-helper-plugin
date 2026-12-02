package org.openstreetmap.josm.plugins.dl.geaddresshelper.napr.matching

import org.openstreetmap.josm.plugins.dl.geaddresshelper.tools.STREET_STATUS_AND_ABBR_SET

data class MatchResult(
    val fWordList: List<MutablePair<String, MatchStatus>>,
    val sWordList: List<MutablePair<String, MatchStatus>>,
    val flags: MutableList<MatchFlag>,
    val totalLevenshtein: Int
) : Comparable<MatchResult> {
    /** Логика такая, что нам интересны только строки, равные или большие по количеству слов на 1 */
    fun isMatched(): Boolean {
        // если есть цифры - то должно быть полное совпадение
        if (flags.contains(MatchFlag.CONTAINS_DIGIT) && getNotMatch() > 0) return false
        //нам интересны только строки, равные или большие по количеству слов на 1
        if (fWordList.size - sWordList.size !in -1..1) return false
        // должно быть не более 2 отличающегося слова в сумме в обоих словах
        if (getNotMatch() > 2) return false
        // Обязательно должно быть хотя бы 2 совпадения (статусная часть и еще что-нибудь)
        if (getMatch() + getFuzzyMatch() < 2) return false
        // улица Ивана Иванова и переулок Ивана Иванова
        if (getNotMatch() == 2 && STREET_STATUS_AND_ABBR_SET.contains(getNotMatchWord()[0])) return false

        if (getNotMatch() == 2) {
            // улица Михаила Иванова и улица Михаила Петрова
            if (!STREET_STATUS_AND_ABBR_SET.contains(getNotMatchWord()[0])
                //улица В Ленина и улица Ленина
                && !isAbbr(getNotMatchWord()[0], getNotMatchWord()[1])
            ) return false
        }
        return true
    }

    private fun isAbbr(str1: String, str2: String): Boolean {
        if (str1.startsWith(str2)) return true
        if (str2.startsWith(str1)) return true
        return false
    }

    private fun getNotMatchWord(): List<String> {
        return listOf(
            fWordList.filter { it.second == MatchStatus.NOT_MATCHED },
            sWordList.filter { it.second == MatchStatus.NOT_MATCHED })
            .flatten()
            .map { it.first }
    }


    /** @return количество совпавших слов, включая FUZZY_MATCHED */
    private fun getMatch(): Int {
        return fWordList.count { it.second == MatchStatus.MATCHED }
    }

    /** @return количество полностью не совпавших слов */
    private fun getNotMatch(): Int {
        return listOf(
            fWordList.count { it.second == MatchStatus.NOT_MATCHED },
            sWordList.count { it.second == MatchStatus.NOT_MATCHED })
            .sum()
    }

    /** @return количество частично совпавших слов */
    private fun getFuzzyMatch(): Int {
        return fWordList.count { it.second == MatchStatus.FUZZY_MATCHED }
    }

    /** Меньшее - наиболее совпавшее  */
    override fun compareTo(other: MatchResult): Int {
        val comparator = compareBy<MatchResult> { it.getNotMatch() }
            .thenBy { it.flags.size }
            .thenBy { it.totalLevenshtein }
        return comparator.compare(this, other)
    }


}
