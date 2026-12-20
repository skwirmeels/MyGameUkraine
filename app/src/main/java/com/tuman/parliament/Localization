package com.tuman.parliament

enum class Lang(val code: String) {
    UK("UK"), RU("RU"), BE("BE"), PL("PL"), EN("EN"), DE("DE"), FR("FR"), ES("ES")
}

object Loc {
    var current: Lang = Lang.UK

    private val dict: Map<String, Map<Lang, String>> = mapOf(
        "tab_front" to mapOf(
            Lang.UK to "Карта", Lang.RU to "Карта", Lang.BE to "Карта",
            Lang.PL to "Mapa", Lang.EN to "Map", Lang.DE to "Karte",
            Lang.FR to "Carte", Lang.ES to "Mapa"
        ),
        "tab_econ" to mapOf(
            Lang.UK to "Бюджет (50)", Lang.RU to "Бюджет (50)", Lang.BE to "Бюджэт (50)",
            Lang.PL to "Budżet (50)", Lang.EN to "Budget (50)", Lang.DE to "Haushalt (50)",
            Lang.FR to "Budget (50)", Lang.ES to "Presupuesto"
        ),
        "tab_ind" to mapOf(
            Lang.UK to "Заводи/Ферми", Lang.RU to "Заводы/Фермы", Lang.BE to "Заводы/Фермы",
            Lang.PL to "Fabryki/Farmy", Lang.EN to "Factories/Farms", Lang.DE to "Fabriken/Farmen",
            Lang.FR to "Usines/Fermes", Lang.ES to "Fábricas/Granjas"
        ),
        "tab_rada" to mapOf(
            Lang.UK to "Рада / Роль", Lang.RU to "Рада / Роль", Lang.BE to "Рада / Роля",
            Lang.PL to "Rada / Rola", Lang.EN to "Rada / Role", Lang.DE to "Rada / Rolle",
            Lang.FR to "Rada / Rôle", Lang.ES to "Rada / Rol"
        ),
        "tab_elec" to mapOf(
            Lang.UK to "Вибори (27)", Lang.RU to "Выборы (27)", Lang.BE to "Выбары (27)",
            Lang.PL to "Wybory (27)", Lang.EN to "Elections (27)", Lang.DE to "Wahlen (27)",
            Lang.FR to "Élections (27)", Lang.ES to "Elecciones"
        ),
        "tab_logs" to mapOf(
            Lang.UK to "Хроніка", Lang.RU to "Хроника", Lang.BE to "Хроніка",
            Lang.PL to "Kronika", Lang.EN to "Chronicle", Lang.DE to "Chronik",
            Lang.FR to "Chronique", Lang.ES to "Crónica"
        ),
        "propose_bill" to mapOf(
            Lang.UK to "ЗАПРОПОНУВАТИ ЗАКОН", Lang.RU to "ПРЕДЛОЖИТЬ ЗАКОН",
            Lang.BE to "ПРАПАНАВАЦЬ ЗАКОН", Lang.PL to "ZAPROPONUJ USTAWĘ",
            Lang.EN to "PROPOSE BILL", Lang.DE to "GESETZ VORSCHLAGEN",
            Lang.FR to "PROPOSER LOI", Lang.ES to "PROPONER LEY"
        ),
        "nbu_intervene" to mapOf(
            Lang.UK to "Інтервенція НБУ (-3 млрд ЗВР -> курс)", Lang.RU to "Интервенция НБУ (-3 млрд ЗВР -> курс)",
            Lang.BE to "Інтэрвенцыя НБ (-3 млрд ЗВР)", Lang.PL to "Interwencja NBU (-3 mld ZWR)",
            Lang.EN to "NBU FX Intervention (-3B FX)", Lang.DE to "NBU-Intervention (-3 Mrd)",
            Lang.FR to "Intervention BNU (-3B)", Lang.ES to "Intervención BNU (-3B)"
        ),
        "print_money" to mapOf(
            Lang.UK to "Друк гривні (+40 млрд, +інфляція)", Lang.RU to "Печать гривны (+40 млрд, +инфляция)",
            Lang.BE to "Друк валюты (+40 млрд, +інфляцыя)", Lang.PL to "Dodruk waluty (+40 mld, +inflacja)",
            Lang.EN to "Print Money (+40B, +Inflation)", Lang.DE to "Geld drucken (+40 Mrd, +Inflation)",
            Lang.FR to "Planche à billets (+40B, +inflation)", Lang.ES to "Imprimir dinero (+40B, +inflación)"
        ),
        "dossier" to mapOf(
            Lang.UK to "Досьє (+/-)", Lang.RU to "Досье (+/-)", Lang.BE to "Дасье (+/-)",
            Lang.PL to "Akta (+/-)", Lang.EN to "Dossier (+/-)", Lang.DE to "Dossier (+/-)",
            Lang.FR to "Dossier (+/-)", Lang.ES to "Dossier (+/-)"
        ),
        "support" to mapOf(
            Lang.UK to "Підтримати", Lang.RU to "Поддержать", Lang.BE to "Падтрымаць",
            Lang.PL to "Poprzyj", Lang.EN to "Support", Lang.DE to "Unterstützen",
            Lang.FR to "Soutenir", Lang.ES to "Apoyar"
        ),
        "condemn" to mapOf(
            Lang.UK to "Засудити", Lang.RU to "Осудить", Lang.BE to "Асудзіць",
            Lang.PL to "Potęp", Lang.EN to "Condemn", Lang.DE to "Verurteilen",
            Lang.FR to "Condamner", Lang.ES to "Condenar"
        )
    )

    fun t(key: String): String = dict[key]?.get(current) ?: dict[key]?.get(Lang.UK) ?: key
}
