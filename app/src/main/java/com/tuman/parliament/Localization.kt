package com.tuman.parliament

enum class Lang(val code: String) {
    UK("UK")
}

object Loc {
    var current: Lang = Lang.UK

    private val dict: Map<String, String> = mapOf(
        "tab_front" to "Карта",
        "tab_econ" to "Бюджет (50)",
        "tab_ind" to "Економіка/Ресурси",
        "tab_rada" to "Рада / Роль",
        "tab_elec" to "Вибори (27)",
        "tab_logs" to "Хроніка",
        "propose_bill" to "ЗАПРОПОНУВАТИ ЗАКОН",
        "nbu_intervene" to "Інтервенція НБУ (-3 млрд ЗВР -> курс)",
        "print_money" to "Друк гривні (+40 млрд, +інфляція)",
        "dossier" to "Досьє (+/-)",
        "support" to "Підтримати",
        "condemn" to "Засудити"
    )

    fun t(key: String): String = dict[key] ?: key
}
