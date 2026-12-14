package org.openstreetmap.josm.plugins.dl.geaddresshelper.tools

object GeRuTransliterator {

    private val mapping: Map<Char, String> = mapOf(
        'ა' to "а",
        'ბ' to "б",
        'გ' to "г",
        'დ' to "д",
        'ე' to "е",
        'ვ' to "в",
        'ზ' to "з",
        'თ' to "т",
        'ი' to "и",
        'კ' to "к",
        'ლ' to "л",
        'მ' to "м",
        'ნ' to "н",
        'ო' to "о",
        'პ' to "п",
        'ჟ' to "ж",
        'რ' to "р",
        'ს' to "с",
        'ტ' to "т",
        'უ' to "у",
        'ფ' to "ф", // в традиционной русской передаче грузинских имён/топонимов часто «п»
        'ქ' to "к",
        'ღ' to "г", // гортанный/фрикативный звук, в кириллице обычно передаётся как «г»
        'ყ' to "к", // абруптивный увулярный, в русской передаче чаще всего «к» (иногда «къ»)
        'შ' to "ш",
        'ჩ' to "ч",
        'ც' to "ц",
        'ძ' to "дз",
        'წ' to "ц",
        'ჭ' to "ч",
        'ხ' to "х",
        'ჯ' to "дж",
        'ჰ' to "х" // в начале слов/имён часто «х» или «г» (например, «ჰამლეტ» -> «Гамлет» / «Хамлет»)
    )

    fun transliterate(text: String): String {
        val sb = StringBuilder(text.length * 2)
        for (ch in text) {
            sb.append(mapping[ch] ?: ch)
        }
        return sb.toString()
    }

}

